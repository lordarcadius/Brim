package com.vipuljha.brim.domain.usecase

import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSettings @Inject constructor(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<UserSettings> = settings.settings
}

/**
 * Saves a settings change and keeps reminders consistent with it.
 *
 * - Changing the interval, window, days or master switch, or resuming, restarts the countdown.
 * - Pausing or switching reminders off closes an open reminder as Skipped.
 * - Any change to reminders or alerts recomputes the alarm.
 */
class UpdateSettings @Inject constructor(
    private val settings: SettingsRepository,
    private val events: ReminderEventRepository,
    private val scheduler: ReminderScheduler,
    private val clock: Clock
) {
    suspend operator fun invoke(transform: (UserSettings) -> UserSettings): UserSettings {
        val now = clock.instant()
        lateinit var before: UserSettings
        val after = settings.update { old ->
            before = old
            val new = transform(old)
            if (restartsCountdown(old, new)) new.copy(scheduleChangedAt = now) else new
        }
        if (stopsReminders(before, after, now)) {
            events.openEvent()?.let { events.update(it.copy(outcome = ReminderOutcome.SKIPPED, snoozedUntil = null)) }
        }
        if (before.schedule != after.schedule || before.pause != after.pause || before.alerts != after.alerts ||
            before.onboardingCompleted != after.onboardingCompleted
        ) {
            scheduler.reschedule()
        }
        return after
    }

    private fun restartsCountdown(old: UserSettings, new: UserSettings): Boolean {
        val scheduleChanged = old.schedule.copy(resetOnDrink = false) != new.schedule.copy(resetOnDrink = false)
        val resumed = old.pause != PauseState.None && new.pause == PauseState.None
        return scheduleChanged || resumed
    }

    private fun stopsReminders(old: UserSettings, new: UserSettings, now: Instant): Boolean {
        val switchedOff = old.schedule.enabled && !new.schedule.enabled
        val paused = !old.pause.isActiveAt(now) && new.pause.isActiveAt(now)
        return switchedOff || paused
    }
}
