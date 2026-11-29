package com.vipuljha.brim.feature.settings

import com.vipuljha.brim.domain.reminders.ReminderPlanner
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderSchedule
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Pause choices and their end times (PLAN §5.4 "Pause and master switch"). */
object PauseLogic {
    /** Start of the next active hours that begin on a later calendar day. */
    fun tomorrowStart(schedule: ReminderSchedule, clock: Clock): Instant {
        val today = clock.instant().atZone(clock.zone).toLocalDate()
        return (1L..8L).firstNotNullOfOrNull {
            ReminderPlanner.occurrenceOn(schedule, today.plusDays(it), clock.zone)?.start
        }
            ?: clock.instant().plus(Duration.ofDays(1))
    }

    fun choices(schedule: ReminderSchedule, clock: Clock): PauseSheetState {
        val now = clock.instant().atZone(clock.zone)
        val tomorrow = tomorrowStart(schedule, clock).atZone(clock.zone)
        return PauseSheetState(
            hourBackAt = now.plusHours(1).toLocalTime(),
            tomorrowAt = tomorrow.toLocalTime(),
            tomorrowDay = tomorrow.dayOfWeek,
            today = now.dayOfWeek
        )
    }

    fun pauseFor(option: PauseOption, schedule: ReminderSchedule, clock: Clock): PauseState = when (option) {
        PauseOption.Hour -> PauseState.Until(clock.instant().plus(Duration.ofHours(1)))
        PauseOption.Tomorrow -> PauseState.Until(tomorrowStart(schedule, clock))
        PauseOption.Indefinite -> PauseState.Indefinitely
    }
}
