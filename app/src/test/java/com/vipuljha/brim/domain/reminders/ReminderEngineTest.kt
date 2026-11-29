package com.vipuljha.brim.domain.reminders

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.ActiveWindow
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.NagSettings
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.ReminderSchedule
import com.vipuljha.brim.model.UserSettings
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Test

class ReminderEngineTest {
    private val zone = ZoneId.of("Europe/London")
    private fun at(text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private val settings = UserSettings(
        onboardingCompleted = true,
        schedule = ReminderSchedule(window = ActiveWindow(LocalTime.of(8, 0), LocalTime.of(22, 0)))
    )

    private fun event(
        fired: String,
        outcome: ReminderOutcome = ReminderOutcome.PENDING,
        style: AlertStyle = AlertStyle.HEADS_UP,
        snoozedUntil: Instant? = null,
        nagRound: Int = 0,
        repostCount: Int = 0,
        escalation: Int = 0
    ) = ReminderEvent(
        id = 7,
        scheduledAt = at(fired),
        firedAt = at(fired),
        alertStyle = style,
        outcome = outcome,
        snoozedUntil = snoozedUntil,
        nagRound = nagRound,
        repostCount = repostCount,
        escalationLevel = escalation,
        lastAlertedAt = at(fired),
        zone = zone
    )

    private fun plan(
        now: String,
        settings: UserSettings = this.settings,
        open: ReminderEvent? = null,
        lastFired: String? = open?.let {
            null
        }
    ) = ReminderEngine.plan(settings, at(now), zone, open, lastFired?.let(::at) ?: open?.firedAt, lastDrinkAt = null)

    @Test
    fun withNothingOpenTheNextIsTheRegularReminder() {
        val plan = plan("2026-11-30T10:10", lastFired = "2026-11-30T10:00")!!
        assertThat(plan.kind).isEqualTo(AlarmKind.REGULAR)
        assertThat(plan.at).isEqualTo(at("2026-11-30T11:00"))
    }

    @Test
    fun whenTheAlarmFiresTheRegularReminderIsDue() {
        val firing = ReminderEngine.plan(
            settings,
            at("2026-11-30T11:00:00.050"),
            zone,
            open = null,
            lastFiredAt = at("2026-11-30T10:00"),
            lastDrinkAt = null,
            due = true
        )!!
        assertThat(firing.kind).isEqualTo(AlarmKind.REGULAR)
        assertThat(firing.at).isAtMost(at("2026-11-30T11:00:00.050"))
    }

    @Test
    fun anOverdueReminderIsScheduledAMinuteOutButIsDueWhenThatAlarmFires() {
        val scheduled = plan("2026-11-30T12:30", lastFired = "2026-11-30T10:00")!!
        assertThat(scheduled.at).isEqualTo(at("2026-11-30T12:31"))

        val firing = ReminderEngine.plan(
            settings,
            at("2026-11-30T12:31"),
            zone,
            open = null,
            lastFiredAt = at("2026-11-30T10:00"),
            lastDrinkAt = null,
            due = true
        )!!
        assertThat(firing.at).isAtMost(at("2026-11-30T12:31"))
    }

    @Test
    fun aSnoozeComesBackAtItsTime() {
        val open = event("2026-11-30T10:00", outcome = ReminderOutcome.SNOOZED, snoozedUntil = at("2026-11-30T10:10"))
        val plan = plan("2026-11-30T10:01", open = open)!!
        assertThat(plan.kind).isEqualTo(AlarmKind.SNOOZE)
        assertThat(plan.at).isEqualTo(at("2026-11-30T10:10"))
        assertThat(plan.eventId).isEqualTo(7)
    }

    @Test
    fun nagRoundsFollowTheLastAlertThenTheReminderCloses() {
        val nagging = settings.copy(
            alerts = settings.alerts.copy(
                nag = NagSettings(enabled = true, interval = Duration.ofMinutes(15), rounds = 2)
            )
        )
        assertThat(plan("2026-11-30T10:01", nagging, event("2026-11-30T10:00"))!!.let { it.kind to it.at })
            .isEqualTo(AlarmKind.NAG to at("2026-11-30T10:15"))
        assertThat(
            plan("2026-11-30T10:31", nagging, event("2026-11-30T10:30", nagRound = 2))!!.let {
                it.kind to it.at
            }
        )
            .isEqualTo(AlarmKind.CLOSE to at("2026-11-30T10:45"))
    }

    @Test
    fun stickyNudgesRePeekUpToThreeTimes() {
        val nudge = settings.copy(alerts = settings.alerts.copy(style = AlertStyle.STICKY_HEADS_UP))
        assertThat(
            plan("2026-11-30T10:01", nudge, event("2026-11-30T10:00", style = AlertStyle.STICKY_HEADS_UP))!!.kind
        ).isEqualTo(AlarmKind.REPEEK)
        assertThat(
            plan(
                "2026-11-30T10:01",
                nudge,
                event("2026-11-30T10:00", style = AlertStyle.STICKY_HEADS_UP, repostCount = 3)
            )!!.kind
        )
            .isEqualTo(AlarmKind.REGULAR)
    }

    @Test
    fun anAlarmStopsRingingAfterItsTimeout() {
        val alarm = settings.copy(alerts = settings.alerts.copy(style = AlertStyle.ALARM))
        val plan = plan("2026-11-30T10:00:30", alarm, event("2026-11-30T10:00", style = AlertStyle.ALARM))!!
        assertThat(plan.kind).isEqualTo(AlarmKind.TIMEOUT)
        assertThat(plan.at).isEqualTo(at("2026-11-30T10:02"))
        assertThat(plan.alarmClock).isTrue()
    }

    @Test
    fun nothingRingsPastTheEndOfActiveHours() {
        val nagging = settings.copy(
            alerts = settings.alerts.copy(
                nag = NagSettings(enabled = true, interval = Duration.ofMinutes(30), rounds = 2)
            )
        )
        val plan = plan("2026-11-30T21:50", nagging, event("2026-11-30T21:45"))!!
        assertThat(plan.kind).isEqualTo(AlarmKind.CLOSE)
        assertThat(plan.at).isEqualTo(at("2026-11-30T22:00"))
    }

    @Test
    fun noPlanWhenRemindersAreOffAndNothingIsOpen() {
        val off = settings.copy(schedule = settings.schedule.copy(enabled = false))
        assertThat(plan("2026-11-30T10:00", off)).isNull()
    }

    @Test
    fun messagesPickTheMostSpecificContext() {
        fun context(
            kind: AlarmKind = AlarmKind.REGULAR,
            total: Int = 800,
            first: Boolean = false,
            missed: Int = 0,
            last: Boolean = false,
            elapsed: Float = 0.5f
        ) = ReminderEngine.messageContext(
            kind,
            totalMl = total,
            goalMl = 2000,
            glassMl = 250,
            firstToday = first,
            missedToday = missed,
            lastOfDay = last,
            dayElapsed = elapsed
        )

        assertThat(context(kind = AlarmKind.NAG)).isEqualTo(MessageContext.Nag)
        assertThat(context(kind = AlarmKind.SNOOZE)).isEqualTo(MessageContext.Snoozed)
        assertThat(context(total = 2100)).isEqualTo(MessageContext.GoalDone)
        assertThat(context(last = true)).isEqualTo(MessageContext.Last)
        assertThat(context(total = 1800)).isEqualTo(MessageContext.NearGoal)
        assertThat(context(missed = 2)).isEqualTo(MessageContext.MissedSeveral)
        assertThat(context(first = true, total = 0)).isEqualTo(MessageContext.First)
        assertThat(context(total = 400, elapsed = 0.6f)).isEqualTo(MessageContext.Behind)
        assertThat(context(total = 1200, elapsed = 0.5f)).isEqualTo(MessageContext.OnTrack)
        assertThat(context(total = 900, elapsed = 0.5f)).isEqualTo(MessageContext.General)
    }

    @Test
    fun aReminderDueExactlyAtTheEndOfActiveHoursStillFires() {
        val firing = ReminderEngine.plan(
            settings,
            at("2026-11-30T22:00:00.050"),
            zone,
            open = null,
            lastFiredAt = at("2026-11-30T21:00"),
            lastDrinkAt = null,
            due = true
        )!!
        assertThat(firing.kind).isEqualTo(AlarmKind.REGULAR)
        assertThat(firing.at).isAtMost(at("2026-11-30T22:00:00.050"))
    }

    @Test
    fun anAlarmDeliveredHoursLateAtNightDoesNotRing() {
        val firing = ReminderEngine.plan(
            settings,
            at("2026-11-30T23:40"),
            zone,
            open = null,
            lastFiredAt = at("2026-11-30T21:00"),
            lastDrinkAt = null,
            due = true
        )!!
        assertThat(firing.at).isEqualTo(at("2026-12-01T08:00"))
    }

    @Test
    fun aSnoozeIsNotCutShortByTheNextRegularReminder() {
        val snoozed =
            event("2026-11-30T10:00", outcome = ReminderOutcome.SNOOZED, snoozedUntil = at("2026-11-30T11:05"))
        val plan = plan("2026-11-30T10:56", open = snoozed)!!
        assertThat(plan.kind).isEqualTo(AlarmKind.SNOOZE)
        assertThat(plan.at).isEqualTo(at("2026-11-30T11:05"))
    }

    @Test
    fun theNextRegularReminderCountsFromTheLatestAlert() {
        val realerted = event("2026-11-30T10:00").copy(lastAlertedAt = at("2026-11-30T11:05"))
        val plan = plan("2026-11-30T11:05:30", open = realerted)!!
        assertThat(plan.kind).isEqualTo(AlarmKind.REGULAR)
        assertThat(plan.at).isEqualTo(at("2026-11-30T12:05"))
    }

    @Test
    fun aLastCallAtTheEndOfActiveHoursGetsTimeBeforeItCloses() {
        val lastCall = event("2026-11-30T21:30").copy(lastAlertedAt = at("2026-11-30T22:00"))
        val plan = plan("2026-11-30T22:00:01", open = lastCall)!!
        assertThat(plan.kind).isEqualTo(AlarmKind.CLOSE)
        assertThat(plan.at).isAtLeast(at("2026-11-30T22:10"))
    }
}
