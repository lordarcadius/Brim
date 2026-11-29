package com.vipuljha.brim.model

import com.google.common.truth.Truth.assertThat
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Test

class ModelTest {
    private val kolkata = ZoneId.of("Asia/Kolkata")

    @Test
    fun intakeEntry_knowsItsLocalDayAndMinute() {
        val entry = IntakeEntry(
            amount = Volume(250),
            timestamp = Instant.parse("2026-11-28T20:15:00Z"),
            zone = kolkata
        )

        assertThat(entry.localDate).isEqualTo(LocalDate.of(2026, 11, 29))
        assertThat(entry.localMinuteOfDay).isEqualTo(1 * 60 + 45)
    }

    @Test
    fun reminderEvent_isOpenWhileAlertingOrWaitingForASnooze() {
        val event = ReminderEvent(
            scheduledAt = Instant.parse("2026-11-29T08:00:00Z"),
            firedAt = Instant.parse("2026-11-29T08:00:00Z"),
            alertStyle = AlertStyle.HEADS_UP,
            zone = kolkata
        )
        val snoozedUntil = Instant.parse("2026-11-29T08:10:00Z")

        assertThat(event.isOpen).isTrue()
        assertThat(event.copy(outcome = ReminderOutcome.SNOOZED, snoozedUntil = snoozedUntil).isOpen).isTrue()
        assertThat(event.copy(outcome = ReminderOutcome.SNOOZED).isOpen).isFalse()
        assertThat(event.copy(outcome = ReminderOutcome.DRANK).isOpen).isFalse()
        assertThat(event.copy(outcome = ReminderOutcome.SKIPPED).isOpen).isFalse()
        assertThat(event.copy(outcome = ReminderOutcome.MISSED).isOpen).isFalse()
    }

    @Test
    fun reminderEvent_localDayFollowsTheFiringTime() {
        val event = ReminderEvent(
            scheduledAt = Instant.parse("2026-11-28T18:25:00Z"),
            firedAt = Instant.parse("2026-11-28T18:35:00Z"),
            alertStyle = AlertStyle.ALARM,
            zone = kolkata
        )

        assertThat(event.localDate).isEqualTo(LocalDate.of(2026, 11, 29))
        assertThat(event.localMinuteOfDay).isEqualTo(5)
    }

    @Test
    fun activeWindow_crossesMidnightWhenItEndsAtOrBeforeItsStart() {
        assertThat(ActiveWindow(LocalTime.of(8, 0), LocalTime.of(22, 0)).crossesMidnight).isFalse()
        assertThat(ActiveWindow(LocalTime.of(22, 0), LocalTime.of(6, 0)).crossesMidnight).isTrue()
        assertThat(ActiveWindow(LocalTime.of(9, 0), LocalTime.of(9, 0)).crossesMidnight).isTrue()
    }

    @Test
    fun userSettings_defaultsMatchThePlan() {
        val settings = UserSettings()

        assertThat(settings.onboardingCompleted).isFalse()
        assertThat(settings.glassSize).isEqualTo(Volume(250))
        assertThat(settings.quickAddSizes).containsExactly(Volume(150), Volume(250), Volume(330), Volume(500)).inOrder()
        assertThat(settings.unit).isEqualTo(VolumeUnit.ML)
        assertThat(settings.pause).isEqualTo(PauseState.None)
        assertThat(settings.scheduleChangedAt).isNull()
        assertThat(settings.theme).isEqualTo(ThemeMode.SYSTEM)
        assertThat(settings.dynamicColor).isFalse()
        assertThat(settings.lastCelebratedDay).isNull()
    }

    @Test
    fun reminderSchedule_defaultsMatchThePlan() {
        val schedule = UserSettings().schedule

        assertThat(schedule.enabled).isTrue()
        assertThat(schedule.interval).isEqualTo(Duration.ofMinutes(60))
        assertThat(schedule.window).isEqualTo(ActiveWindow(LocalTime.of(8, 0), LocalTime.of(22, 0)))
        assertThat(schedule.days).containsExactlyElementsIn(DayOfWeek.entries)
        assertThat(schedule.resetOnDrink).isTrue()
    }

    @Test
    fun alertSettings_defaultsMatchThePlan() {
        val alerts = UserSettings().alerts

        assertThat(alerts.style).isEqualTo(AlertStyle.HEADS_UP)
        assertThat(alerts.snoozeOptions.map { it.toMinutes() }).containsExactly(5L, 10L, 15L, 30L).inOrder()
        assertThat(alerts.defaultSnooze).isEqualTo(Duration.ofMinutes(10))
        assertThat(alerts.stickyRepost).isFalse()
        assertThat(alerts.rePeekInterval).isEqualTo(Duration.ofMinutes(15))
        assertThat(alerts.nag).isEqualTo(NagSettings(enabled = false, interval = Duration.ofMinutes(15), rounds = 2))
        assertThat(alerts.nag.escalate).isFalse()
        assertThat(alerts.alarmSoundUri).isNull()
        assertThat(alerts.vibrate).isTrue()
        assertThat(alerts.alarmTimeout).isEqualTo(Duration.ofMinutes(2))
    }

    @Test
    fun pauseState_untilAnInstant_isActiveOnlyBeforeIt() {
        val until = Instant.parse("2026-11-29T10:00:00Z")

        assertThat(PauseState.Until(until).isActiveAt(until.minusSeconds(1))).isTrue()
        assertThat(PauseState.Until(until).isActiveAt(until)).isFalse()
        assertThat(PauseState.Indefinitely.isActiveAt(until)).isTrue()
        assertThat(PauseState.None.isActiveAt(until)).isFalse()
    }

    @Test
    fun dateRange_listsEveryDayInclusive() {
        val range = DateRange(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 12, 1))

        assertThat(range.days()).containsExactly(
            LocalDate.of(2026, 11, 28),
            LocalDate.of(2026, 11, 29),
            LocalDate.of(2026, 11, 30),
            LocalDate.of(2026, 12, 1)
        ).inOrder()
        assertThat(range.length).isEqualTo(4)
        assertThat(LocalDate.of(2026, 11, 30) in range).isTrue()
        assertThat(LocalDate.of(2026, 12, 2) in range).isFalse()
    }

    @Test
    fun dateRange_weekStartsOnMonday_andMonthCoversTheWholeMonth() {
        assertThat(DateRange.weekOf(LocalDate.of(2026, 11, 29)))
            .isEqualTo(DateRange(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29)))
        assertThat(DateRange.monthOf(YearMonth.of(2026, 2)))
            .isEqualTo(DateRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
    }

    @Test
    fun outcomeBreakdown_answeredRateCountsDrankAndSnoozedAmongResolved() {
        val breakdown = OutcomeBreakdown(drank = 71, snoozed = 17, skipped = 2, missed = 10, pending = 1)

        assertThat(breakdown.total).isEqualTo(101)
        assertThat(breakdown.resolved).isEqualTo(100)
        assertThat(breakdown.answeredRate).isWithin(1e-9).of(0.88)
        assertThat(OutcomeBreakdown(pending = 1).answeredRate).isNull()
    }

    @Test
    fun dayProgress_metOnceTheTotalReachesTheGoal() {
        val day = LocalDate.of(2026, 11, 29)

        assertThat(DayProgress(day, Volume(1999), Volume(2000)).met).isFalse()
        assertThat(DayProgress(day, Volume(2000), Volume(2000)).met).isTrue()
        assertThat(DayProgress(day, Volume(500), Volume(2000)).fraction).isEqualTo(0.25f)
        assertThat(DayProgress(day, Volume(3000), Volume(2000)).fraction).isEqualTo(1.5f)
    }
}
