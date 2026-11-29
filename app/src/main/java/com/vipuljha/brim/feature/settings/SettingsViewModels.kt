package com.vipuljha.brim.feature.settings

import androidx.lifecycle.viewModelScope
import com.vipuljha.brim.domain.CurrentDay
import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.domain.reminders.ReminderPlanner
import com.vipuljha.brim.domain.usecase.EraseAllData
import com.vipuljha.brim.domain.usecase.ExportBackup
import com.vipuljha.brim.domain.usecase.GoalForDay
import com.vipuljha.brim.domain.usecase.ObserveSettings
import com.vipuljha.brim.domain.usecase.ObserveToday
import com.vipuljha.brim.domain.usecase.RestoreBackup
import com.vipuljha.brim.domain.usecase.SetGoal
import com.vipuljha.brim.domain.usecase.UpdateSettings
import com.vipuljha.brim.feature.home.PauseEnd
import com.vipuljha.brim.model.ActiveWindow
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.BackupImportResult
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderSchedule
import com.vipuljha.brim.model.ThemeMode
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.model.needsFullScreen
import com.vipuljha.brim.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import javax.inject.Inject

fun AlertStyle.toChoice(): StyleChoice = when (this) {
    AlertStyle.HEADS_UP -> StyleChoice.Notification
    AlertStyle.STICKY -> StyleChoice.Sticky
    AlertStyle.STICKY_HEADS_UP -> StyleChoice.StickyNudge
    AlertStyle.FULL_SCREEN -> StyleChoice.FullScreen
    AlertStyle.ALARM -> StyleChoice.Alarm
}

fun StyleChoice.toAlertStyle(): AlertStyle = when (this) {
    StyleChoice.Notification -> AlertStyle.HEADS_UP
    StyleChoice.Sticky -> AlertStyle.STICKY
    StyleChoice.StickyNudge -> AlertStyle.STICKY_HEADS_UP
    StyleChoice.FullScreen -> AlertStyle.FULL_SCREEN
    StyleChoice.Alarm -> AlertStyle.ALARM
}

sealed interface SettingsEffect {
    data object OpenReminders : SettingsEffect

    data object OpenReliability : SettingsEffect

    data object OpenPrivacy : SettingsEffect

    data object OpenLicenses : SettingsEffect

    data object OpenDesignLab : SettingsEffect

    data object EditGoal : SettingsEffect

    data object EditGlass : SettingsEffect

    data object EditQuickAmounts : SettingsEffect

    data object PickBackupFile : SettingsEffect

    data object PickRestoreFile : SettingsEffect

    data object ConfirmErase : SettingsEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettings,
    currentDay: CurrentDay,
    goalForDay: GoalForDay,
    private val updateSettings: UpdateSettings,
    private val setGoal: SetGoal,
    private val exportBackup: ExportBackup,
    private val restoreBackup: RestoreBackup,
    private val eraseAllData: EraseAllData,
    private val device: DeviceStatusSource
) : MviViewModel<SettingsUiState?, SettingsIntent, SettingsEffect>() {
    private val backup = MutableStateFlow(BackupStatus.Idle)
    private val goal = currentDay.changes().flatMapLatest { goalForDay.observe(it) }

    override val state: StateFlow<SettingsUiState?> = combine(observeSettings(), goal, device.status, backup) { s,
                                                                                                                goal,
                                                                                                                status,
                                                                                                                backup
        ->
        SettingsUiState(
            remindersOn = s.schedule.enabled,
            intervalMinutes = s.schedule.interval.toMinutes().toInt(),
            start = s.schedule.window.start,
            end = s.schedule.window.end,
            reliabilityIssues = status.issueCount(s.alerts.style),
            goalMl = goal.ml,
            glassMl = s.glassSize.ml,
            quickAmountsMl = s.quickAddSizes.map { it.ml }.filter { it != s.glassSize.ml }.take(3).toImmutableList(),
            ounces = s.unit == VolumeUnit.FL_OZ,
            theme = when (s.theme) {
                ThemeMode.SYSTEM -> ThemeChoice.Automatic
                ThemeMode.LIGHT -> ThemeChoice.Light
                ThemeMode.DARK -> ThemeChoice.Dark
            },
            wallpaperColors = s.dynamicColor,
            backup = backup,
            version = ""
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    override fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.OpenReminders -> emit(SettingsEffect.OpenReminders)

            SettingsIntent.OpenReliability -> emit(SettingsEffect.OpenReliability)

            SettingsIntent.OpenPrivacy -> emit(SettingsEffect.OpenPrivacy)

            SettingsIntent.OpenLicenses -> emit(SettingsEffect.OpenLicenses)

            SettingsIntent.OpenDesignLab -> emit(SettingsEffect.OpenDesignLab)

            SettingsIntent.EditGoal -> emit(SettingsEffect.EditGoal)

            SettingsIntent.EditGlass -> emit(SettingsEffect.EditGlass)

            SettingsIntent.EditQuickAmounts -> emit(SettingsEffect.EditQuickAmounts)

            is SettingsIntent.SetOunces -> update {
                it.copy(unit = if (intent.ounces) VolumeUnit.FL_OZ else VolumeUnit.ML)
            }

            is SettingsIntent.SetTheme -> update {
                it.copy(
                    theme = when (intent.theme) {
                        ThemeChoice.Automatic -> ThemeMode.SYSTEM
                        ThemeChoice.Light -> ThemeMode.LIGHT
                        ThemeChoice.Dark -> ThemeMode.DARK
                    }
                )
            }

            is SettingsIntent.SetWallpaperColors -> update { it.copy(dynamicColor = intent.on) }

            SettingsIntent.SaveBackup -> emit(SettingsEffect.PickBackupFile)

            SettingsIntent.RestoreBackup -> emit(SettingsEffect.PickRestoreFile)

            SettingsIntent.EraseAll -> emit(SettingsEffect.ConfirmErase)
        }
    }

    fun setGoal(ml: Int) {
        viewModelScope.launch { setGoal(Volume(ml)) }
    }

    fun setGlass(ml: Int) = update { it.copy(glassSize = Volume(ml)) }

    fun setQuickAmounts(ml: List<Int>) = update { settings -> settings.copy(quickAddSizes = ml.sorted().map(::Volume)) }

    /** Writes the backup with [write]; reports the result on the Settings row. */
    fun saveBackup(write: suspend (String) -> Unit) {
        viewModelScope.launch {
            backup.value = BackupStatus.Working
            backup.value = runCatching { write(exportBackup()) }.fold({ BackupStatus.Saved }, { BackupStatus.Failed })
        }
    }

    /** Restores from backup text; returns false (through [onResult]) when the file isn't a Brim backup. */
    fun restore(json: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(restoreBackup(json) is BackupImportResult.Restored) }
    }

    fun eraseAll() {
        viewModelScope.launch { eraseAllData() }
    }

    fun refreshDevice() = device.refresh()

    private fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { updateSettings(transform) }
    }
}

sealed interface RemindersEffect {
    data object Back : RemindersEffect

    data object ShowPause : RemindersEffect

    data class PickTime(val start: Boolean, val current: LocalTime) : RemindersEffect

    data class CustomInterval(val current: Int) : RemindersEffect

    data class PickSound(val currentUri: String?) : RemindersEffect

    data object OpenStyle : RemindersEffect

    data object OpenReliability : RemindersEffect
}

@HiltViewModel
class RemindersViewModel @Inject constructor(
    observeSettings: ObserveSettings,
    observeToday: ObserveToday,
    private val updateSettings: UpdateSettings,
    private val device: DeviceStatusSource,
    private val clock: Clock
) : MviViewModel<RemindersUiState?, RemindersIntent, RemindersEffect>() {
    private val settings = observeSettings().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    override val state: StateFlow<RemindersUiState?> = combine(observeSettings(), observeToday(), device.status) { s,
                                                                                                                   day,
                                                                                                                   status
        ->
        val now = clock.instant()
        val next = ReminderPlanner.nextRegular(
            s.schedule,
            s.pause,
            now,
            clock.zone,
            day.events.maxOfOrNull { it.firedAt },
            day.entries.maxOfOrNull { it.timestamp },
            s.scheduleChangedAt
        )
        val localNow = now.atZone(clock.zone)
        RemindersUiState(
            on = s.schedule.enabled,
            paused = pauseEnd(s.pause, now),
            nextAt = next?.atZone(clock.zone)?.toLocalTime(),
            minutesUntilNext = next?.let { Duration.between(now, it).toMinutes().toInt() } ?: 0,
            intervalMinutes = s.schedule.interval.toMinutes().toInt(),
            start = s.schedule.window.start,
            end = s.schedule.window.end,
            days = s.schedule.days.toImmutableSet(),
            restartAfterDrink = s.schedule.resetOnDrink,
            style = s.alerts.style.toChoice(),
            snoozeMinutes = s.alerts.defaultSnooze.toMinutes().toInt(),
            nagOn = s.alerts.nag.enabled,
            nagRounds = s.alerts.nag.rounds,
            nagGapMinutes = s.alerts.nag.interval.toMinutes().toInt(),
            stickyRepost = s.alerts.stickyRepost,
            alarmSoundName = s.alerts.alarmSoundUri,
            vibrate = s.alerts.vibrate,
            reliable = status.topIssue() == null,
            nowMinute = localNow.hour * 60 + localNow.minute
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    override fun onIntent(intent: RemindersIntent) {
        when (intent) {
            RemindersIntent.Back -> emit(RemindersEffect.Back)

            is RemindersIntent.SetOn -> schedule { it.copy(enabled = intent.on) }

            RemindersIntent.Pause -> emit(RemindersEffect.ShowPause)

            RemindersIntent.Resume -> update { it.copy(pause = PauseState.None) }

            is RemindersIntent.SetInterval -> setInterval(intent.minutes)

            RemindersIntent.CustomInterval -> emit(RemindersEffect.CustomInterval(state.value?.intervalMinutes ?: 60))

            RemindersIntent.PickStart -> state.value?.let {
                emit(RemindersEffect.PickTime(start = true, current = it.start))
            }

            RemindersIntent.PickEnd -> state.value?.let {
                emit(RemindersEffect.PickTime(start = false, current = it.end))
            }

            is RemindersIntent.ToggleDay -> schedule { s ->
                s.copy(
                    days = if (intent.day in
                        s.days
                    ) {
                        s.days - intent.day
                    } else {
                        s.days + intent.day
                    }
                )
            }

            is RemindersIntent.SetRestart -> schedule { it.copy(resetOnDrink = intent.on) }

            RemindersIntent.OpenStyle -> emit(RemindersEffect.OpenStyle)

            is RemindersIntent.SetSnooze -> update {
                it.copy(alerts = it.alerts.copy(defaultSnooze = Duration.ofMinutes(intent.minutes.toLong())))
            }

            is RemindersIntent.SetNag -> update {
                it.copy(alerts = it.alerts.copy(nag = it.alerts.nag.copy(enabled = intent.on)))
            }

            is RemindersIntent.SetStickyRepost -> update {
                it.copy(alerts = it.alerts.copy(stickyRepost = intent.on))
            }

            RemindersIntent.PickSound -> emit(RemindersEffect.PickSound(settings.value?.alerts?.alarmSoundUri))

            is RemindersIntent.SetVibrate -> update { it.copy(alerts = it.alerts.copy(vibrate = intent.on)) }

            RemindersIntent.OpenReliability -> emit(RemindersEffect.OpenReliability)
        }
    }

    fun setInterval(minutes: Int) = schedule {
        it.copy(interval = Duration.ofMinutes(minutes.coerceAtLeast(15).toLong()))
    }

    fun setTime(start: Boolean, time: LocalTime) = schedule {
        it.copy(window = if (start) ActiveWindow(time, it.window.end) else ActiveWindow(it.window.start, time))
    }

    fun setSound(uri: String?) = update { it.copy(alerts = it.alerts.copy(alarmSoundUri = uri)) }

    fun pauseChoices(): PauseSheetState = PauseLogic.choices(settings.value?.schedule ?: ReminderSchedule(), clock)

    fun pause(option: PauseOption) {
        val schedule = settings.value?.schedule ?: ReminderSchedule()
        update { it.copy(pause = PauseLogic.pauseFor(option, schedule, clock)) }
    }

    private fun schedule(transform: (ReminderSchedule) -> ReminderSchedule) = update {
        it.copy(schedule = transform(it.schedule))
    }

    private fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { updateSettings(transform) }
    }

    private fun pauseEnd(pause: PauseState, now: Instant): PauseEnd? = when (pause) {
        PauseState.None -> null

        PauseState.Indefinitely -> PauseEnd.Indefinite

        is PauseState.Until -> if (!pause.isActiveAt(now)) {
            null
        } else if (pause.until.atZone(clock.zone).toLocalDate() == now.atZone(clock.zone).toLocalDate()) {
            PauseEnd.At(pause.until.atZone(clock.zone).toLocalTime())
        } else {
            PauseEnd.Tomorrow
        }
    }
}

sealed interface StyleEffect {
    data object Back : StyleEffect

    data object ExplainFullScreen : StyleEffect
}

@HiltViewModel
class ReminderStyleViewModel @Inject constructor(
    observeSettings: ObserveSettings,
    private val updateSettings: UpdateSettings,
    private val device: DeviceStatusSource
) : MviViewModel<StyleUiState?, StyleIntent, StyleEffect>() {
    private val askedOnce = MutableStateFlow(false)

    override val state: StateFlow<StyleUiState?> = combine(observeSettings(), device.status, askedOnce) { s,
                                                                                                          status,
                                                                                                          asked
        ->
        StyleUiState(
            selected = s.alerts.style.toChoice(),
            fullScreenAllowed = status.fullScreenAllowed,
            deniedOnce =
                asked && !status.fullScreenAllowed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    override fun onIntent(intent: StyleIntent) {
        when (intent) {
            StyleIntent.Back -> emit(StyleEffect.Back)

            is StyleIntent.Select -> {
                viewModelScope.launch {
                    updateSettings { it.copy(alerts = it.alerts.copy(style = intent.style.toAlertStyle())) }
                }
                if (intent.style.toAlertStyle().needsFullScreen && !device.status.value.fullScreenAllowed) {
                    askedOnce.value = true
                    emit(StyleEffect.ExplainFullScreen)
                }
            }
        }
    }

    fun refreshDevice() = device.refresh()
}

sealed interface ReliabilityEffect {
    data object Back : ReliabilityEffect

    data class Open(val item: ReliabilityItem) : ReliabilityEffect
}

@HiltViewModel
class ReliabilityViewModel @Inject constructor(
    observeSettings: ObserveSettings,
    private val device: DeviceStatusSource
) : MviViewModel<ReliabilityUiState?, ReliabilityIntent, ReliabilityEffect>() {
    override val state: StateFlow<ReliabilityUiState?> = combine(observeSettings(), device.status) { s, status ->
        ReliabilityUiState(
            battery = when {
                status.backgroundRestricted -> BatteryState.Restricted
                status.batteryUnrestricted -> BatteryState.Unrestricted
                else -> BatteryState.Optimized
            },
            notificationsOn = status.notificationsAllowed,
            exactAlarmsOn = status.exactAlarmsAllowed,
            channelsOn = status.reminderChannelsOn,
            fullScreenOn = if (s.alerts.style.needsFullScreen) status.fullScreenAllowed else null,
            maker = status.manufacturer.takeIf { it.equals("samsung", ignoreCase = true) }?.let { "Samsung" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    override fun onIntent(intent: ReliabilityIntent) {
        when (intent) {
            ReliabilityIntent.Back -> emit(ReliabilityEffect.Back)
            is ReliabilityIntent.Fix -> emit(ReliabilityEffect.Open(intent.item))
            ReliabilityIntent.OpenBatterySettings -> emit(ReliabilityEffect.Open(ReliabilityItem.Battery))
        }
    }

    fun refreshDevice() = device.refresh()
}
