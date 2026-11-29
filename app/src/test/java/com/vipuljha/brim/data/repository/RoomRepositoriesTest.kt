package com.vipuljha.brim.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.DailyTotal
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.HourlyTotal
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.OutcomeBreakdown
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.ReminderStats
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.goalChange
import com.vipuljha.brim.testing.inMemoryDatabase
import com.vipuljha.brim.testing.intakeEntry
import com.vipuljha.brim.testing.reminderEvent
import java.time.Duration
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomRepositoriesTest {
    private val db = inMemoryDatabase()
    private val intake = RoomIntakeRepository(db.intakeDao())
    private val events = RoomReminderEventRepository(db.reminderEventDao())
    private val goals = RoomGoalRepository(db.goalChangeDao())
    private val transactions = RoomTransactionRunner(db)

    @After
    fun close() = db.close()

    @Test
    fun intake_roundTripsEveryField_andStoresTheLocalDayOfItsZone() = runTest {
        val kolkata = ZoneId.of("Asia/Kolkata")
        val eventId = events.add(reminderEvent())
        val entry = intakeEntry(
            ml = 330,
            timestamp = at(day(11, 28), 23, 50),
            source = IntakeSource.REMINDER,
            reminderEventId = eventId,
            zone = kolkata
        )

        val id = intake.add(entry)

        assertThat(intake.get(id)).isEqualTo(entry.copy(id = id))
        val stored = db.intakeDao().get(id)!!
        assertThat(stored.localEpochDay).isEqualTo(entry.localDate.toEpochDay())
        assertThat(stored.localMinuteOfDay).isEqualTo(entry.localMinuteOfDay)
        assertThat(stored.zoneId).isEqualTo("Asia/Kolkata")
    }

    @Test
    fun intake_keepsAnExplicitId_updatesAndDeletes() = runTest {
        intake.add(intakeEntry(id = 42, ml = 250))

        intake.update(intake.get(42)!!.copy(amount = Volume(500), timestamp = at(day(11, 27), 8)))
        assertThat(intake.get(42)!!.amount).isEqualTo(Volume(500))
        assertThat(db.intakeDao().get(42)!!.localEpochDay).isEqualTo(day(11, 27).toEpochDay())

        intake.delete(42)
        assertThat(intake.get(42)).isNull()
    }

    @Test
    fun intake_flowsAndAggregates() = runTest {
        goals.save(goalChange(day(11, 1), 2000))
        goals.save(goalChange(day(11, 29), 2500))
        intake.add(intakeEntry(ml = 500, timestamp = at(day(11, 28), 9)))
        intake.add(intakeEntry(ml = 250, timestamp = at(day(11, 29), 9, 30)))
        intake.add(intakeEntry(ml = 330, timestamp = at(day(11, 29), 15)))

        val today = DateRange(day(11, 29), day(11, 29))
        assertThat(
            intake.observeEntries(today).first().map {
                it.amount
            }
        ).containsExactly(Volume(250), Volume(330)).inOrder()
        assertThat(intake.observeAllEntries().first().map { it.amount.ml }).containsExactly(330, 250, 500).inOrder()
        assertThat(intake.observeTotal(day(11, 29)).first()).isEqualTo(Volume(580))
        assertThat(intake.latest()!!.amount).isEqualTo(Volume(330))
        assertThat(intake.observeDailyTotals().first()).containsExactly(
            DailyTotal(day(11, 28), Volume(500)),
            DailyTotal(day(11, 29), Volume(580))
        ).inOrder()
        assertThat(intake.observeDailyProgress(null).first()).containsExactly(
            DayProgress(day(11, 28), Volume(500), Volume(2000)),
            DayProgress(day(11, 29), Volume(580), Volume(2500))
        ).inOrder()
        assertThat(intake.observeDailyProgress(today).first()).hasSize(1)
        assertThat(intake.observeHourlyTotals(today).first()).containsExactly(
            HourlyTotal(9, Volume(250), 1),
            HourlyTotal(15, Volume(330), 1)
        ).inOrder()
        assertThat(intake.observeHourlyTotals(null).first().first()).isEqualTo(HourlyTotal(9, Volume(750), 2))
    }

    @Test
    fun events_roundTripEveryField() = runTest {
        val event = ReminderEvent(
            scheduledAt = at(day(11, 29), 10),
            firedAt = at(day(11, 29), 10, 1),
            alertStyle = AlertStyle.ALARM,
            outcome = ReminderOutcome.SNOOZED,
            respondedAt = at(day(11, 29), 10, 3),
            snoozeCount = 2,
            escalationLevel = 1,
            nagRound = 1,
            repostCount = 3,
            lastAlertedAt = at(day(11, 29), 10, 20),
            snoozedUntil = at(day(11, 29), 10, 30),
            zone = ZoneId.of("America/New_York")
        )

        val id = events.add(event)

        assertThat(events.get(id)).isEqualTo(event.copy(id = id))
        assertThat(events.openEvent()!!.id).isEqualTo(id)
        assertThat(events.latest()!!.id).isEqualTo(id)
        events.update(event.copy(id = id, outcome = ReminderOutcome.DRANK, snoozedUntil = null))
        assertThat(events.openEvent()).isNull()
    }

    @Test
    fun events_flowsAndStats() = runTest {
        events.add(
            reminderEvent(
                firedAt = at(day(11, 29), 9),
                outcome = ReminderOutcome.DRANK,
                respondedAt = at(day(11, 29), 9, 2)
            )
        )
        events.add(reminderEvent(firedAt = at(day(11, 29), 10), outcome = ReminderOutcome.MISSED, snoozeCount = 1))
        events.add(reminderEvent(firedAt = at(day(11, 20), 10), outcome = ReminderOutcome.MISSED))

        val today = DateRange(day(11, 29), day(11, 29))
        assertThat(events.observeEvents(today).first()).hasSize(2)
        assertThat(events.observeAllEvents().first().first().firedAt).isEqualTo(at(day(11, 29), 10))
        assertThat(events.observeStats(today).first()).isEqualTo(
            ReminderStats(OutcomeBreakdown(drank = 1, missed = 1), Duration.ofMinutes(2), 0.5)
        )
        assertThat(events.observeStats(null).first().outcomes.missed).isEqualTo(2)
        assertThat(events.observeStats(DateRange(day(1, 1), day(1, 2))).first()).isEqualTo(ReminderStats.EMPTY)
    }

    @Test
    fun goals_saveReplacesTheSameDay_andResolveWithFallbacks() = runTest {
        assertThat(goals.goalFor(day(11, 29))).isEqualTo(GoalChange.DEFAULT_GOAL)
        goals.save(goalChange(day(11, 1), 1800))
        goals.save(goalChange(day(11, 20), 2000))
        goals.save(goalChange(day(11, 20), 2200))

        assertThat(goals.observeChanges().first().map { it.goal }).containsExactly(Volume(1800), Volume(2200)).inOrder()
        assertThat(goals.goalFor(day(10, 1))).isEqualTo(Volume(1800))
        assertThat(goals.goalFor(day(11, 25))).isEqualTo(Volume(2200))
        assertThat(goals.changeOn(day(11, 20))!!.goal).isEqualTo(Volume(2200))
        assertThat(goals.latestBefore(day(11, 20))!!.goal).isEqualTo(Volume(1800))
        goals.observeGoalFor(day(11, 25)).test {
            assertThat(awaitItem()).isEqualTo(Volume(2200))
            goals.deleteOn(day(11, 20))
            assertThat(awaitItem()).isEqualTo(Volume(1800))
        }
    }

    @Test
    fun transaction_commitsAllWritesTogether() = runTest {
        transactions.inTransaction {
            val eventId = events.add(reminderEvent())
            intake.add(intakeEntry(reminderEventId = eventId))
        }

        assertThat(intake.observeAllEntries().first().single().reminderEventId).isNotNull()
    }

    @Test
    fun transaction_rollsBackEverythingWhenItFails() = runTest {
        val result = runCatching {
            transactions.inTransaction {
                intake.add(intakeEntry())
                error("boom")
            }
        }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalStateException::class.java)
        assertThat(intake.observeAllEntries().first()).isEmpty()
    }
}
