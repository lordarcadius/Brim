package com.vipuljha.brim.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.domain.usecase.SetGoal
import com.vipuljha.brim.domain.usecase.UpdateSettings
import com.vipuljha.brim.model.ActiveWindow
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.DeviceStatus
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface OnboardingEffect {
    data object RequestNotifications : OnboardingEffect

    data object OpenExactAlarmSettings : OnboardingEffect

    data object OpenBatterySettings : OnboardingEffect

    data object OpenFullScreenSettings : OnboardingEffect

    data class PickTime(val wake: Boolean) : OnboardingEffect

    data object Finished : OnboardingEffect
}

/** Which permission rows the user has already tapped (for notifications: is it blocked), so "not allowed" can show as denied. */
private data class Asked(
    val notifications: Boolean = false,
    val exact: Boolean = false,
    val battery: Boolean = false,
    val fullScreen: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val updateSettings: UpdateSettings,
    private val setGoal: SetGoal,
    private val device: DeviceStatusSource,
    private val saved: SavedStateHandle
) : MviViewModel<OnboardingUiState, OnboardingIntent, OnboardingEffect>() {
    // Kept in saved state: step 3 sends people to system settings, where Android may stop the app.
    private val choices = MutableStateFlow(restore(saved))
    private val asked = MutableStateFlow(Asked())

    override val state: StateFlow<OnboardingUiState> = combine(choices, asked, device.status) {
            choices,
            asked,
            status
        ->
        choices.copy(permissions = permissions(status, asked))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OnboardingUiState())

    override fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            OnboardingIntent.Next -> choices.update { c ->
                c.copy(step = OnboardingStep.entries.getOrElse(c.step.ordinal + 1) { c.step })
            }

            OnboardingIntent.Back -> choices.update { c ->
                c.copy(step = OnboardingStep.entries.getOrElse(c.step.ordinal - 1) { c.step })
            }

            is OnboardingIntent.SetGoal -> choices.update { it.copy(goalMl = intent.ml) }

            is OnboardingIntent.SetGlass -> choices.update { it.copy(glassMl = intent.ml) }

            is OnboardingIntent.SetOunces -> choices.update { it.copy(ounces = intent.ounces) }

            is OnboardingIntent.SetInterval -> choices.update { it.copy(intervalMinutes = intent.minutes) }

            is OnboardingIntent.SetStyle -> choices.update { it.copy(style = intent.style) }

            OnboardingIntent.PickWake -> emit(OnboardingEffect.PickTime(wake = true))

            OnboardingIntent.PickBed -> emit(OnboardingEffect.PickTime(wake = false))

            OnboardingIntent.RequestNotifications -> emit(OnboardingEffect.RequestNotifications)

            OnboardingIntent.RequestExactAlarms -> {
                asked.update { it.copy(exact = true) }
                emit(OnboardingEffect.OpenExactAlarmSettings)
            }

            OnboardingIntent.CheckBattery -> {
                asked.update { it.copy(battery = true) }
                emit(OnboardingEffect.OpenBatterySettings)
            }

            OnboardingIntent.RequestFullScreen -> {
                asked.update { it.copy(fullScreen = true) }
                emit(OnboardingEffect.OpenFullScreenSettings)
            }

            OnboardingIntent.Finish -> finish()
        }
    }

    init {
        viewModelScope.launch { choices.collect { save(saved, it) } }
    }

    // Equal times would make a 24-hour window, with reminders all night.
    fun setWake(time: LocalTime) = choices.update { if (time == it.bed) it else it.copy(wake = time) }

    fun setBed(time: LocalTime) = choices.update { if (time == it.wake) it else it.copy(bed = time) }

    fun refreshDevice() = device.refresh()

    /** Whether Android will still show its notification dialog; once blocked, the row offers settings. */
    fun setNotificationsBlocked(blocked: Boolean) = asked.update { it.copy(notifications = blocked) }

    private fun finish() {
        val c = choices.value
        viewModelScope.launch {
            setGoal(Volume(c.goalMl))
            updateSettings { settings ->
                settings.copy(
                    onboardingCompleted = true,
                    glassSize = Volume(c.glassMl),
                    quickAddSizes = listOf(150, 330, 500).map(::Volume),
                    unit = if (c.ounces) VolumeUnit.FL_OZ else VolumeUnit.ML,
                    schedule = settings.schedule.copy(
                        enabled = true,
                        interval = Duration.ofMinutes(c.intervalMinutes.toLong()),
                        window = ActiveWindow(c.wake, c.bed)
                    ),
                    alerts = settings.alerts.copy(
                        style = if (c.style ==
                            StartStyle.Alarm
                        ) {
                            AlertStyle.ALARM
                        } else {
                            AlertStyle.HEADS_UP
                        }
                    )
                )
            }
            emit(OnboardingEffect.Finished)
        }
    }

    private fun permissions(status: DeviceStatus, asked: Asked) = PermissionsState(
        notifications = status(status.notificationsAllowed, asked.notifications),
        exactAlarms = status(status.exactAlarmsAllowed, asked.exact),
        batteryOk = asked.battery && !status.backgroundRestricted,
        fullScreen = status(status.fullScreenAllowed, asked.fullScreen)
    )

    private fun status(allowed: Boolean, asked: Boolean) = when {
        allowed -> PermissionStatus.Granted
        asked -> PermissionStatus.Denied
        else -> PermissionStatus.NotAsked
    }
}

private fun restore(saved: SavedStateHandle): OnboardingUiState {
    val defaults = OnboardingUiState()
    return OnboardingUiState(
        step = saved.get<String>(KEY_STEP)?.let(OnboardingStep::valueOf) ?: defaults.step,
        goalMl = saved[KEY_GOAL] ?: defaults.goalMl,
        glassMl = saved[KEY_GLASS] ?: defaults.glassMl,
        ounces = saved[KEY_OUNCES] ?: defaults.ounces,
        wake = saved.get<Int>(KEY_WAKE)?.let { LocalTime.ofSecondOfDay(it * 60L) } ?: defaults.wake,
        bed = saved.get<Int>(KEY_BED)?.let { LocalTime.ofSecondOfDay(it * 60L) } ?: defaults.bed,
        intervalMinutes = saved[KEY_INTERVAL] ?: defaults.intervalMinutes,
        style = saved.get<String>(KEY_STYLE)?.let(StartStyle::valueOf) ?: defaults.style
    )
}

private fun save(saved: SavedStateHandle, c: OnboardingUiState) {
    saved[KEY_STEP] = c.step.name
    saved[KEY_GOAL] = c.goalMl
    saved[KEY_GLASS] = c.glassMl
    saved[KEY_OUNCES] = c.ounces
    saved[KEY_WAKE] = c.wake.toSecondOfDay() / 60
    saved[KEY_BED] = c.bed.toSecondOfDay() / 60
    saved[KEY_INTERVAL] = c.intervalMinutes
    saved[KEY_STYLE] = c.style.name
}

private const val KEY_STEP = "step"
private const val KEY_GOAL = "goal"
private const val KEY_GLASS = "glass"
private const val KEY_OUNCES = "ounces"
private const val KEY_WAKE = "wake"
private const val KEY_BED = "bed"
private const val KEY_INTERVAL = "interval"
private const val KEY_STYLE = "style"
