package com.vipuljha.brim.domain.reminders

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.ActiveWindow
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderSchedule
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Test

class ReminderPlannerTest {
    private val zone = ZoneId.of("Europe/London")
    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private val day = ReminderSchedule(
        enabled = true,
        interval = Duration.ofMinutes(60),
        window = ActiveWindow(LocalTime.of(8, 0), LocalTime.of(22, 0)),
        days = DayOfWeek.entries.toSet()
    )

    private fun next(
        schedule: ReminderSchedule = day,
        now: Instant,
        lastReminder: Instant? = null,
        lastDrink: Instant? = null,
        changedAt: Instant? = null,
        pause: PauseState = PauseState.None
    ) = ReminderPlanner.nextRegular(schedule, pause, now, zone, lastReminder, lastDrink, changedAt)

    @Test
    fun nextIsOneIntervalAfterTheLatestAnchor() {
        val now = at("2026-11-30T10:10")
        assertThat(next(now = now, lastReminder = at("2026-11-30T10:00"))).isEqualTo(at("2026-11-30T11:00"))
    }

    @Test
    fun aDrinkRestartsTheCountdownWhenResetOnDrinkIsOn() {
        val now = at("2026-11-30T10:40")
        assertThat(next(now = now, lastReminder = at("2026-11-30T10:00"), lastDrink = at("2026-11-30T10:30")))
            .isEqualTo(at("2026-11-30T11:30"))
        assertThat(
            next(
                day.copy(resetOnDrink = false),
                now = now,
                lastReminder = at("2026-11-30T10:00"),
                lastDrink = at("2026-11-30T10:30")
            )
        )
            .isEqualTo(at("2026-11-30T11:00"))
    }

    @Test
    fun anOverdueReminderFiresOneMinuteFromNow() {
        val now = at("2026-11-30T13:00")
        assertThat(next(now = now, lastReminder = at("2026-11-30T10:00"))).isEqualTo(at("2026-11-30T13:01"))
    }

    @Test
    fun theWindowEndIsInclusiveAndPastItMovesToTomorrowsStart() {
        assertThat(
            next(now = at("2026-11-30T21:10"), lastReminder = at("2026-11-30T21:00"))
        ).isEqualTo(at("2026-11-30T22:00"))
        assertThat(
            next(now = at("2026-11-30T22:05"), lastReminder = at("2026-11-30T22:00"))
        ).isEqualTo(at("2026-12-01T08:00"))
    }

    @Test
    fun theFirstReminderOfTheDayLandsAtWakeTime() {
        assertThat(
            next(now = at("2026-12-01T06:30"), lastReminder = at("2026-11-30T22:00"))
        ).isEqualTo(at("2026-12-01T08:00"))
    }

    @Test
    fun overnightWindowsBelongToTheDayTheyStart() {
        val night = day.copy(
            window = ActiveWindow(LocalTime.of(22, 0), LocalTime.of(6, 0)),
            days = setOf(DayOfWeek.MONDAY)
        )
        // Monday 30 Nov 2026: 22:00 Monday to 06:00 Tuesday is Monday's occurrence.
        assertThat(
            next(night, now = at("2026-12-01T02:10"), lastReminder = at("2026-12-01T02:00"))
        ).isEqualTo(at("2026-12-01T03:00"))
        assertThat(
            next(night, now = at("2026-12-01T06:30"), lastReminder = at("2026-12-01T06:00"))
        ).isEqualTo(at("2026-12-07T22:00"))
    }

    @Test
    fun daysThatAreOffAreSkipped() {
        val weekdays = day.copy(days = DayOfWeek.entries.filter { it.value <= 5 }.toSet())
        // Friday 4 Dec 2026, after the window: the next is Monday 7 Dec at 08:00.
        assertThat(
            next(weekdays, now = at("2026-12-04T22:30"), lastReminder = at("2026-12-04T22:00"))
        ).isEqualTo(at("2026-12-07T08:00"))
    }

    @Test
    fun noReminderWhenOffPausedIndefinitelyOrNoDays() {
        val now = at("2026-11-30T10:00")
        assertThat(next(day.copy(enabled = false), now = now)).isNull()
        assertThat(next(now = now, pause = PauseState.Indefinitely)).isNull()
        assertThat(next(day.copy(days = emptySet()), now = now)).isNull()
    }

    @Test
    fun aPauseHoldsRemindersUntilItEnds() {
        val now = at("2026-11-30T10:10")
        val pause = PauseState.Until(at("2026-11-30T12:30"))
        assertThat(
            next(now = now, lastReminder = at("2026-11-30T10:00"), pause = pause)
        ).isEqualTo(at("2026-11-30T12:30"))
    }

    @Test
    fun changingTheScheduleRestartsTheCountdown() {
        val now = at("2026-11-30T10:50")
        assertThat(next(now = now, lastReminder = at("2026-11-30T10:00"), changedAt = at("2026-11-30T10:45")))
            .isEqualTo(at("2026-11-30T11:45"))
    }

    @Test
    fun withNoHistoryTheCountdownStartsNow() {
        assertThat(next(now = at("2026-11-30T10:00"))).isEqualTo(at("2026-11-30T11:00"))
    }

    @Test
    fun snoozeInsideTheWindowIsKept() {
        assertThat(ReminderPlanner.snoozeTarget(day, at("2026-11-30T15:00"), Duration.ofMinutes(10), zone))
            .isEqualTo(at("2026-11-30T15:10"))
    }

    @Test
    fun snoozePastTheWindowClampsToItsEnd() {
        assertThat(ReminderPlanner.snoozeTarget(day, at("2026-11-30T21:50"), Duration.ofMinutes(30), zone))
            .isEqualTo(at("2026-11-30T22:00"))
    }

    @Test
    fun noSnoozeWhenTheWindowEndsWithinAMinute() {
        assertThat(ReminderPlanner.snoozeTarget(day, at("2026-11-30T21:59:30"), Duration.ofMinutes(10), zone)).isNull()
    }

    @Test
    fun windowEdgesInADstGapShiftForward() {
        val early = day.copy(window = ActiveWindow(LocalTime.of(1, 30), LocalTime.of(22, 0)))
        // 29 Mar 2026 London skips 01:00–02:00, so 01:30 becomes 02:30 local (01:30 UTC).
        val result = next(early, now = at("2026-03-29T00:10"), lastReminder = at("2026-03-28T22:00"))
        assertThat(result).isEqualTo(Instant.parse("2026-03-29T01:30:00Z"))
    }
}
