package com.vipuljha.brim.domain.usecase

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.ReminderOutcome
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

class ObserveDaysTest {
    private val clock = FakeClock(at(day(11, 29), 13))
    private val currentDay = FakeCurrentDay(clock)
    private val goals = FakeGoalRepository(goalChange(day(11, 1), 2000))
    private val intake = FakeIntakeRepository(goals)
    private val events = FakeReminderEventRepository()
    private val observeToday = ObserveToday(intake, events, goals, currentDay, Dispatchers.Unconfined)
    private val observeHistory = ObserveHistory(intake, events, goals, Dispatchers.Unconfined)

    @Test
    fun today_hasTodaysDrinksRemindersAndGoal() = runTest {
        intake.add(intakeEntry(ml = 500, timestamp = at(day(11, 28), 20)))
        intake.add(intakeEntry(ml = 250, timestamp = at(day(11, 29), 9)))
        intake.add(intakeEntry(ml = 330, timestamp = at(day(11, 29), 11)))
        events.add(reminderEvent(firedAt = at(day(11, 29), 10), outcome = ReminderOutcome.MISSED))

        observeToday().test {
            val today = awaitItem()
            assertThat(today.date).isEqualTo(day(11, 29))
            assertThat(today.total).isEqualTo(Volume(580))
            assertThat(today.goal).isEqualTo(Volume(2000))
            assertThat(today.entries.map { it.amount }).containsExactly(Volume(250), Volume(330)).inOrder()
            assertThat(today.events.map { it.outcome }).containsExactly(ReminderOutcome.MISSED)
        }
    }

    @Test
    fun today_updatesWhenADrinkIsLogged() = runTest {
        observeToday().test {
            assertThat(awaitItem().total).isEqualTo(Volume.ZERO)
            intake.add(intakeEntry(ml = 250, timestamp = at(day(11, 29), 12)))
            assertThat(awaitItem().total).isEqualTo(Volume(250))
        }
    }

    @Test
    fun today_movesOnAtMidnight() = runTest {
        intake.add(intakeEntry(ml = 250, timestamp = at(day(11, 29), 12)))

        observeToday().test {
            assertThat(awaitItem().total).isEqualTo(Volume(250))
            clock.advanceBy(Duration.ofHours(12))
            currentDay.refresh()
            val tomorrow = awaitItem()
            assertThat(tomorrow.date).isEqualTo(day(11, 30))
            assertThat(tomorrow.total).isEqualTo(Volume.ZERO)
        }
    }

    @Test
    fun history_groupsDrinksAndRemindersByDay_newestFirst() = runTest {
        goals.save(goalChange(day(11, 29), 2500))
        intake.add(intakeEntry(ml = 500, timestamp = at(day(11, 27), 9)))
        intake.add(intakeEntry(ml = 250, timestamp = at(day(11, 29), 9)))
        intake.add(intakeEntry(ml = 330, timestamp = at(day(11, 29), 11)))
        events.add(reminderEvent(firedAt = at(day(11, 28), 10), outcome = ReminderOutcome.MISSED))

        observeHistory().test {
            val days = awaitItem()
            assertThat(days.map { it.date }).containsExactly(day(11, 29), day(11, 28), day(11, 27)).inOrder()
            assertThat(days[0].progress).isEqualTo(DayProgress(day(11, 29), Volume(580), Volume(2500)))
            assertThat(days[0].entries.map { it.amount }).containsExactly(Volume(250), Volume(330)).inOrder()
            assertThat(days[1].entries).isEmpty()
            assertThat(days[1].events).hasSize(1)
            assertThat(days[1].goal).isEqualTo(Volume(2000))
            assertThat(days[2].total).isEqualTo(Volume(500))
        }
    }

    @Test
    fun history_isEmptyBeforeAnyUse() = runTest {
        observeHistory().test {
            assertThat(awaitItem()).isEmpty()
        }
    }
}
