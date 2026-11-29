package com.vipuljha.brim.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.FakeClock
import com.vipuljha.brim.testing.FakeIntakeRepository
import com.vipuljha.brim.testing.FakeReminderEventRepository
import com.vipuljha.brim.testing.FakeReminderScheduler
import com.vipuljha.brim.testing.ImmediateTransactionRunner
import com.vipuljha.brim.testing.TEST_ZONE
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.reminderEvent
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

class LogIntakeTest {
    private val clock = FakeClock(at(day(11, 29), 13))
    private val intake = FakeIntakeRepository()
    private val events = FakeReminderEventRepository()
    private val scheduler = FakeReminderScheduler()
    private val transactions = ImmediateTransactionRunner()
    private val logIntake = LogIntake(intake, events, transactions, scheduler, clock)

    @Test
    fun logsAManualDrinkNow_inTheCurrentZone_andReschedules() = runTest {
        val id = logIntake(Volume(250))

        val entry = intake.get(id)!!
        assertThat(entry.amount).isEqualTo(Volume(250))
        assertThat(entry.timestamp).isEqualTo(clock.instant())
        assertThat(entry.zone).isEqualTo(TEST_ZONE)
        assertThat(entry.source).isEqualTo(IntakeSource.MANUAL)
        assertThat(entry.reminderEventId).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
        assertThat(transactions.transactions).isEqualTo(1)
    }

    @Test
    fun logsADrinkAtAnEarlierTime() = runTest {
        val id = logIntake(Volume(400), at = at(day(11, 28), 21, 15))

        assertThat(intake.get(id)!!.localDate).isEqualTo(day(11, 28))
    }

    @Test
    fun rejectsAnEmptyAmount() = runTest {
        assertThrows(IllegalArgumentException::class.java) { runBlocking { logIntake(Volume(0)) } }

        assertThat(intake.entries.value).isEmpty()
        assertThat(scheduler.rescheduleCount).isEqualTo(0)
    }

    @Test
    fun rejectsATimeInTheFuture() = runTest {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { logIntake(Volume(250), at = clock.instant().plusSeconds(60)) }
        }

        assertThat(intake.entries.value).isEmpty()
    }

    @Test
    fun anyDrinkWhileAReminderIsOpen_resolvesItAsDrank_andLinksTheDrink() = runTest {
        val eventId = events.add(reminderEvent(firedAt = at(day(11, 29), 12, 50)))

        val entryId = logIntake(Volume(250))

        assertThat(intake.get(entryId)!!.reminderEventId).isEqualTo(eventId)
        assertThat(intake.get(entryId)!!.source).isEqualTo(IntakeSource.MANUAL)
        val event = events.get(eventId)!!
        assertThat(event.outcome).isEqualTo(ReminderOutcome.DRANK)
        assertThat(event.respondedAt).isEqualTo(clock.instant())
    }

    @Test
    fun resolvingASnoozedReminder_keepsItsFirstResponseTime() = runTest {
        val firstResponse = at(day(11, 29), 12, 52)
        val eventId = events.add(
            reminderEvent(
                firedAt = at(day(11, 29), 12, 50),
                outcome = ReminderOutcome.SNOOZED,
                respondedAt = firstResponse,
                snoozeCount = 1,
                snoozedUntil = at(day(11, 29), 13, 2)
            )
        )

        logIntake(Volume(250))

        val event = events.get(eventId)!!
        assertThat(event.outcome).isEqualTo(ReminderOutcome.DRANK)
        assertThat(event.respondedAt).isEqualTo(firstResponse)
        assertThat(event.snoozedUntil).isNull()
        assertThat(event.snoozeCount).isEqualTo(1)
    }

    @Test
    fun aDrinkFromBeforeTheReminderFired_leavesTheReminderOpen() = runTest {
        val eventId = events.add(reminderEvent(firedAt = at(day(11, 29), 12, 50)))

        val entryId = logIntake(Volume(250), at = at(day(11, 29), 12, 30))

        assertThat(intake.get(entryId)!!.reminderEventId).isNull()
        assertThat(events.get(eventId)!!.outcome).isEqualTo(ReminderOutcome.PENDING)
    }

    @Test
    fun closedRemindersAreLeftAlone() = runTest {
        val eventId = events.add(reminderEvent(firedAt = at(day(11, 29), 12, 50), outcome = ReminderOutcome.MISSED))

        val entryId = logIntake(Volume(250))

        assertThat(intake.get(entryId)!!.reminderEventId).isNull()
        assertThat(events.get(eventId)!!.outcome).isEqualTo(ReminderOutcome.MISSED)
    }
}
