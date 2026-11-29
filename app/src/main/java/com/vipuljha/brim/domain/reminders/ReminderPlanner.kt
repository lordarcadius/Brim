package com.vipuljha.brim.domain.reminders

import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderSchedule
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** One stretch of active hours, from its start to its (inclusive) end. */
data class Occurrence(val start: Instant, val end: Instant) {
    operator fun contains(t: Instant): Boolean = t >= start && t <= end
}

/** Pure reminder timing from PLAN.md §5.4. */
object ReminderPlanner {
    /** How far ahead an overdue reminder is scheduled, so it never fires the instant a phone wakes. */
    val MIN_LEAD: Duration = Duration.ofMinutes(1)

    /** How late an alarm may arrive and still ring once active hours are over. */
    private val LATE_DELIVERY: Duration = Duration.ofMinutes(10)

    /** The enabled occurrence of the active hours that starts on [date], if that weekday is on. */
    fun occurrenceOn(schedule: ReminderSchedule, date: LocalDate, zone: ZoneId): Occurrence? {
        if (date.dayOfWeek !in schedule.days) return null
        val window = schedule.window
        // ZonedDateTime.of moves a time in a DST gap forward and picks the earlier offset in an overlap.
        val start = ZonedDateTime.of(date, window.start, zone).toInstant()
        val endDate = if (window.crossesMidnight) date.plusDays(1) else date
        val end = ZonedDateTime.of(endDate, window.end, zone).toInstant()
        return Occurrence(start, end)
    }

    /** The occurrence that contains [t], if any. */
    fun occurrenceContaining(schedule: ReminderSchedule, t: Instant, zone: ZoneId): Occurrence? {
        val today = t.atZone(zone).toLocalDate()
        return listOf(today.minusDays(1), today)
            .mapNotNull { occurrenceOn(schedule, it, zone) }
            .firstOrNull { t in it }
    }

    /** [t] itself if it falls in active hours, otherwise the start of the next active stretch. */
    fun inWindow(schedule: ReminderSchedule, t: Instant, zone: ZoneId): Instant? {
        if (occurrenceContaining(schedule, t, zone) != null) return t
        val today = t.atZone(zone).toLocalDate()
        return (0L..8L).asSequence()
            .mapNotNull { occurrenceOn(schedule, today.plusDays(it), zone) }
            .firstOrNull { it.start > t }
            ?.start
    }

    /**
     * The next regular reminder, or null when reminders are off, paused until resumed, or no day is on.
     * The countdown restarts from the latest of the last reminder, the last drink (with reset-on-drink)
     * and the last schedule change.
     */
    fun nextRegular(
        schedule: ReminderSchedule,
        pause: PauseState,
        now: Instant,
        zone: ZoneId,
        lastReminderAt: Instant?,
        lastDrinkAt: Instant?,
        scheduleChangedAt: Instant?,
        lead: Duration = MIN_LEAD
    ): Instant? {
        if (!schedule.enabled || pause is PauseState.Indefinitely || schedule.days.isEmpty()) return null
        val anchor =
            listOfNotNull(lastReminderAt, lastDrinkAt.takeIf { schedule.resetOnDrink }, scheduleChangedAt).maxOrNull()
                ?: now
        // Scheduling never plans in the past. The due check (no lead) keeps the planned time, so a
        // reminder planned for the very end of active hours still counts as due a moment later.
        var base = if (lead.isZero) anchor + schedule.interval else maxOf(anchor + schedule.interval, now + lead)
        if (pause is PauseState.Until && pause.until > base) base = pause.until
        val next = inWindow(schedule, base, zone) ?: return null
        val late = lead.isZero && next < now && Duration.between(next, now) > LATE_DELIVERY
        // An alarm Android held back for a long time doesn't ring outside active hours.
        return if (late && inWindow(schedule, now, zone) != now) inWindow(schedule, now, zone) else next
    }

    /**
     * Where a "Later" lands: now + [snooze] when that's still in active hours, otherwise the end of the
     * current active hours as a last call, or null when they end within a minute.
     */
    fun snoozeTarget(schedule: ReminderSchedule, now: Instant, snooze: Duration, zone: ZoneId): Instant? {
        val target = now + snooze
        val occurrence = occurrenceContaining(schedule, now, zone) ?: return null
        return when {
            target in occurrence -> target
            Duration.between(now, occurrence.end) >= MIN_LEAD -> occurrence.end
            else -> null
        }
    }
}
