package com.vipuljha.brim.feature.alert

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.reminders.ReminderAction
import com.vipuljha.brim.domain.reminders.ReminderPlanner
import com.vipuljha.brim.domain.reminders.ReminderResponder
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.VolumeUnit
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AlertViewModel @Inject constructor(
    private val events: ReminderEventRepository,
    private val intake: IntakeRepository,
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
    private val coordinator: ReminderResponder,
    private val clock: Clock
) : ViewModel() {
    private val mutable = MutableStateFlow<AlertUiState?>(null)
    val state: StateFlow<AlertUiState?> = mutable
    private val closeChannel = Channel<Unit>(Channel.BUFFERED)
    val closes = closeChannel.receiveAsFlow()
    private var eventId = -1L
    private var snoozeDefault = 10

    fun defaultSnooze() = snoozeDefault

    fun load(id: Long) {
        if (eventId == id && mutable.value != null) return
        eventId = id
        viewModelScope.launch {
            val event = events.get(id)?.takeIf { it.isOpen } ?: events.openEvent()
            if (event == null) {
                closeChannel.send(Unit)
                return@launch
            }
            eventId = event.id
            val s = settings.settings.first()
            val now = clock.instant()
            val today = now.atZone(clock.zone).toLocalDate()
            snoozeDefault = s.alerts.defaultSnooze.toMinutes().toInt()
            val target = ReminderPlanner.snoozeTarget(s.schedule, now, s.alerts.defaultSnooze, clock.zone)
            val clamped = target != null && target < now.plus(s.alerts.defaultSnooze)
            mutable.value = AlertUiState(
                time = event.firedAt.atZone(clock.zone).toLocalTime(),
                intakeMl = intake.observeTotal(today).first().ml,
                goalMl = goals.goalFor(today).ml,
                glassMl = s.glassSize.ml,
                ounces = s.unit == VolumeUnit.FL_OZ,
                snoozeOptions = s.alerts.snoozeOptions.map { it.toMinutes().toInt() },
                defaultSnooze = snoozeDefault,
                alarm = event.alertStyle == AlertStyle.ALARM,
                lastCall = if (clamped) target.atZone(clock.zone).toLocalTime() else null,
                canSnooze = target != null
            )
        }
    }

    fun onIntent(intent: AlertIntent) {
        viewModelScope.launch {
            when (intent) {
                AlertIntent.Drank -> {
                    coordinator.respond(ReminderAction.DRANK, eventId)
                    mutable.update { it?.copy(logged = true, intakeMl = it.intakeMl + it.glassMl) }
                    // Let the check mark land before closing (DESIGN.md §4.4, A3).
                    delay(700)
                }

                is AlertIntent.Snooze -> coordinator.respond(ReminderAction.LATER, eventId, intent.minutes)

                AlertIntent.NotNow -> coordinator.respond(ReminderAction.LATER, eventId)
            }
            closeChannel.send(Unit)
        }
    }
}
