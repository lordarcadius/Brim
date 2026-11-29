package com.vipuljha.brim.domain.usecase

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.FakeClock
import com.vipuljha.brim.testing.FakeGoalRepository
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.goalChange
import java.time.Duration
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

class GoalTest {
    private val clock = FakeClock(at(day(11, 29), 13))
    private val goals = FakeGoalRepository()
    private val setGoal = SetGoal(goals, clock)
    private val goalForDay = GoalForDay(goals)

    @Test
    fun withoutAnyGoal_theDefaultApplies() = runTest {
        assertThat(goalForDay(day(11, 29))).isEqualTo(GoalChange.DEFAULT_GOAL)
    }

    @Test
    fun aNewGoal_appliesFromToday() = runTest {
        setGoal(Volume(2500))

        val change = goals.changes.value.single()
        assertThat(change.effectiveFrom).isEqualTo(day(11, 29))
        assertThat(change.goal).isEqualTo(Volume(2500))
        assertThat(change.changedAt).isEqualTo(clock.instant())
        assertThat(goalForDay(day(11, 29))).isEqualTo(Volume(2500))
    }

    @Test
    fun aSecondChangeTheSameDay_overwritesTodaysGoal() = runTest {
        setGoal(Volume(2500))
        clock.advanceBy(Duration.ofHours(1))
        setGoal(Volume(3000))

        assertThat(goals.changes.value.single().goal).isEqualTo(Volume(3000))
    }

    @Test
    fun aChangeOnALaterDay_leavesPastDaysWithTheirGoal() = runTest {
        setGoal(Volume(1800))
        clock.advanceBy(Duration.ofDays(1))
        setGoal(Volume(2200))

        assertThat(goalForDay(day(11, 29))).isEqualTo(Volume(1800))
        assertThat(goalForDay(day(11, 30))).isEqualTo(Volume(2200))
        assertThat(goals.changes.value.map { it.effectiveFrom }).containsExactly(day(11, 29), day(11, 30)).inOrder()
    }

    @Test
    fun settingTheGoalAlreadyInEffect_addsNoHistory() = runTest {
        goals.save(goalChange(day(11, 1), 2000))

        setGoal(Volume(2000))

        assertThat(goals.changes.value.map { it.effectiveFrom }).containsExactly(day(11, 1))
    }

    @Test
    fun changingBackTheSameDay_removesTodaysChange() = runTest {
        goals.save(goalChange(day(11, 1), 2000))
        setGoal(Volume(2600))

        setGoal(Volume(2000))

        assertThat(goals.changes.value.map { it.effectiveFrom }).containsExactly(day(11, 1))
        assertThat(goalForDay(day(11, 29))).isEqualTo(Volume(2000))
    }

    @Test
    fun rejectsAnEmptyGoal() {
        assertThrows(IllegalArgumentException::class.java) { runBlocking { setGoal(Volume(0)) } }
    }

    @Test
    fun goalForDay_canBeObserved() = runTest {
        goalForDay.observe(day(11, 29)).test {
            assertThat(awaitItem()).isEqualTo(GoalChange.DEFAULT_GOAL)
            setGoal(Volume(2400))
            assertThat(awaitItem()).isEqualTo(Volume(2400))
        }
    }
}
