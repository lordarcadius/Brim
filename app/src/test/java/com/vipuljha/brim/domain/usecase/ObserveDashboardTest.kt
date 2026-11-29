package com.vipuljha.brim.domain.usecase

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.Streaks
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.FakeClock
import com.vipuljha.brim.testing.FakeCurrentDay
import com.vipuljha.brim.testing.FakeGoalRepository
import com.vipuljha.brim.testing.FakeIntakeRepository
import com.vipuljha.brim.testing.FakeReminderEventRepository
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.goalChange
import com.vipuljha.brim.testing.intakeEntry
import com.vipuljha.brim.testing.reminderEvent
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ObserveDashboardTest {
    private val clock = FakeClock(at(day(11, 29), 20))
    private val goals = FakeGoalRepository(goalChange(day(11, 20), 2000))
    private val intake = FakeIntakeRepository(goals)
    private val events = FakeReminderEventRepository()
    private val observeDashboard =
        ObserveDashboard(intake, events, goals, FakeCurrentDay(clock), Dispatchers.Unconfined)

    @Test
    fun weekStats_combineIntakeRemindersAndStreaks() = runTest {
        intake.add(intakeEntry(ml = 2000, timestamp = at(day(11, 27), 10)))
        intake.add(intakeEntry(ml = 2000, timestamp = at(day(11, 28), 10)))
        intake.add(intakeEntry(ml = 1000, timestamp = at(day(11, 29), 15)))
        intake.add(intakeEntry(ml = 2000, timestamp = at(day(11, 10), 10)))
        events.add(
            reminderEvent(
                firedAt = at(day(11, 29), 9),
                outcome = ReminderOutcome.DRANK,
                respondedAt = at(day(11, 29), 9, 4),
                snoozeCount = 1
            )
        )
        events.add(reminderEvent(firedAt = at(day(11, 29), 10), outcome = ReminderOutcome.MISSED))
        events.add(reminderEvent(firedAt = at(day(11, 10), 10), outcome = ReminderOutcome.MISSED))

        observeDashboard(DateRange.weekOf(day(11, 29))).test {
            val stats = awaitItem()
            assertThat(stats.today).isEqualTo(day(11, 29))
            assertThat(stats.period.total).isEqualTo(Volume(5000))
            assertThat(stats.period.goalHitDays).isEqualTo(2)
            assertThat(stats.streaks).isEqualTo(Streaks(current = 2, best = 2))
            assertThat(stats.hours.hours[10].total).isEqualTo(Volume(4000))
            assertThat(stats.hours.peakHours).containsExactly(10, 15).inOrder()
            assertThat(stats.reminders.outcomes.drank).isEqualTo(1)
            assertThat(stats.reminders.outcomes.missed).isEqualTo(1)
            assertThat(stats.reminders.averageResponseTime).isEqualTo(Duration.ofMinutes(4))
            assertThat(stats.reminders.averageSnoozesPerReminder).isEqualTo(0.5)
            assertThat(stats.heatmap).hasSize(7)
            assertThat(stats.allTime.firstDay).isEqualTo(day(11, 10))
        }
    }

    @Test
    fun allTime_coversEverythingSinceFirstUse() = runTest {
        intake.add(intakeEntry(ml = 2000, timestamp = at(day(11, 25), 10)))
        events.add(reminderEvent(firedAt = at(day(11, 25), 10), outcome = ReminderOutcome.MISSED))

        observeDashboard(range = null).test {
            val stats = awaitItem()
            assertThat(stats.period.range).isEqualTo(DateRange(day(11, 20), day(11, 29)))
            assertThat(stats.reminders.outcomes.missed).isEqualTo(1)
            assertThat(stats.allTime.daysTracked).isEqualTo(10)
        }
    }

    @Test
    fun allTime_beforeAnyUse_coversJustToday() = runTest {
        val empty =
            ObserveDashboard(
                FakeIntakeRepository(),
                events,
                FakeGoalRepository(),
                FakeCurrentDay(clock),
                Dispatchers.Unconfined
            )

        empty(range = null).test {
            val stats = awaitItem()
            assertThat(stats.period.range).isEqualTo(DateRange(day(11, 29), day(11, 29)))
            assertThat(stats.period.averageDaily).isNull()
        }
    }

    @Test
    fun updatesWhenADrinkIsLogged() = runTest {
        observeDashboard(DateRange.weekOf(day(11, 29))).test {
            assertThat(awaitItem().period.total).isEqualTo(Volume.ZERO)
            intake.add(intakeEntry(ml = 300, timestamp = at(day(11, 29), 12)))
            var latest = awaitItem()
            while (latest.period.total == Volume.ZERO) latest = awaitItem()
            assertThat(latest.period.total).isEqualTo(Volume(300))
            cancelAndIgnoreRemainingEvents()
        }
    }
}
