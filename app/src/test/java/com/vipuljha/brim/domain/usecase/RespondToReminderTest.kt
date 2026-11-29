package com.vipuljha.brim.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.FakeClock
import com.vipuljha.brim.testing.FakeIntakeRepository
import com.vipuljha.brim.testing.FakeReminderEventRepository
import com.vipuljha.brim.testing.FakeReminderScheduler
import com.vipuljha.brim.testing.FakeSettingsRepository
import com.vipuljha.brim.testing.ImmediateTransactionRunner
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.reminderEvent
import java.time.Duration
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

class RespondToReminderTest {
    private val firedAt = at(day(11, 29), 13)
    private val clock = FakeClock(firedAt.plus(Duration.ofMinutes(3)))
    private val intake = FakeIntakeRepository()
    private val events = FakeReminderEventRepository()
    private val settings = FakeSettingsRepository(UserSettings(glassSize = Volume(330)))
    private val scheduler = FakeReminderScheduler()
    private val transactions = ImmediateTransactionRunner()
    private val respond = RespondToReminder(events, intake, settings, transactions, scheduler, clock)

    private suspend fun openReminder() = events.add(reminderEvent(firedAt = firedAt))

    @Test
    fun drank_logsTheUsualGlassLinkedToTheReminder() = runTest {
        val eventId = openReminder()

        assertThat(respond(eventId, ReminderOutcome.DRANK)).isTrue()

        val entry = intake.entries.value.single()
        assertThat(entry.amount).isEqualTo(Volume(330))
        assertThat(entry.source).isEqualTo(IntakeSource.REMINDER)
        assertThat(entry.reminderEventId).isEqualTo(eventId)
        assertThat(entry.timestamp).isEqualTo(clock.instant())
        val event = events.get(eventId)!!
        assertThat(event.outcome).isEqualTo(ReminderOutcome.DRANK)
        assertThat(event.respondedAt).isEqualTo(clock.instant())
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
        assertThat(transactions.transactions).isEqualTo(1)
    }

    @Test
    fun snoozed_countsTheSnoozeAndWaitsTheDefaultLength() = runTest {
        val eventId = openReminder()

        respond(eventId, ReminderOutcome.SNOOZED)

        val event = events.get(eventId)!!
        assertThat(event.outcome).isEqualTo(ReminderOutcome.SNOOZED)
        assertThat(event.snoozeCount).isEqualTo(1)
        assertThat(event.snoozedUntil).isEqualTo(clock.instant().plus(Duration.ofMinutes(10)))
        assertThat(event.respondedAt).isEqualTo(clock.instant())
        assertThat(event.isOpen).isTrue()
        assertThat(intake.entries.value).isEmpty()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun snoozingAgain_keepsTheFirstResponseTime() = runTest {
        val eventId = openReminder()
        val firstResponse = clock.instant()
        respond(eventId, ReminderOutcome.SNOOZED, snooze = Duration.ofMinutes(5))
        clock.advanceBy(Duration.ofMinutes(6))

        respond(eventId, ReminderOutcome.SNOOZED, snooze = Duration.ofMinutes(30))

        val event = events.get(eventId)!!
        assertThat(event.snoozeCount).isEqualTo(2)
        assertThat(event.respondedAt).isEqualTo(firstResponse)
        assertThat(event.snoozedUntil).isEqualTo(clock.instant().plus(Duration.ofMinutes(30)))
    }

    @Test
    fun drankAfterASnooze_closesTheReminder() = runTest {
        val eventId = openReminder()
        respond(eventId, ReminderOutcome.SNOOZED)
        clock.advanceBy(Duration.ofMinutes(10))

        respond(eventId, ReminderOutcome.DRANK)

        val event = events.get(eventId)!!
        assertThat(event.outcome).isEqualTo(ReminderOutcome.DRANK)
        assertThat(event.snoozedUntil).isNull()
        assertThat(event.isOpen).isFalse()
    }

    @Test
    fun skipped_recordsTheResponse() = runTest {
        val eventId = openReminder()

        respond(eventId, ReminderOutcome.SKIPPED)

        val event = events.get(eventId)!!
        assertThat(event.outcome).isEqualTo(ReminderOutcome.SKIPPED)
        assertThat(event.respondedAt).isEqualTo(clock.instant())
    }

    @Test
    fun missed_recordsNoResponseTime() = runTest {
        val eventId = openReminder()

        respond(eventId, ReminderOutcome.MISSED)

        val event = events.get(eventId)!!
        assertThat(event.outcome).isEqualTo(ReminderOutcome.MISSED)
        assertThat(event.respondedAt).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun aClosedReminder_isLeftAlone() = runTest {
        val eventId = events.add(
            reminderEvent(firedAt = firedAt, outcome = ReminderOutcome.DRANK, respondedAt = firedAt)
        )

        assertThat(respond(eventId, ReminderOutcome.DRANK)).isFalse()

        assertThat(intake.entries.value).isEmpty()
        assertThat(scheduler.rescheduleCount).isEqualTo(0)
    }

    @Test
    fun anUnknownReminder_isLeftAlone() = runTest {
        assertThat(respond(404, ReminderOutcome.SKIPPED)).isFalse()
    }

    @Test
    fun pendingIsNotAResponse() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { respond(1, ReminderOutcome.PENDING) }
        }
    }
}
