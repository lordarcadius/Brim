package com.vipuljha.brim.data.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.testing.inMemoryDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoalChangeDaoTest {
    private val db = inMemoryDatabase()
    private val dao = db.goalChangeDao()

    @After
    fun close() = db.close()

    private fun change(day: Long, ml: Int) =
        GoalChangeEntity(effectiveFromEpochDay = day, goalMl = ml, changedAtUtc = day)

    @Test
    fun aSecondChangeOnTheSameDay_replacesTheFirst() = runTest {
        dao.upsertForDay(change(100, 2000))
        dao.upsertForDay(change(100, 2500))

        assertThat(dao.getAll().map { it.goalMl }).containsExactly(2500)
    }

    @Test
    fun goalFor_usesTheLatestChangeOnOrBeforeTheDay() = runTest {
        dao.upsertForDay(change(100, 1800))
        dao.upsertForDay(change(200, 2000))

        assertThat(dao.goalFor(99, defaultGoalMl = 2000)).isEqualTo(1800)
        assertThat(dao.goalFor(150, defaultGoalMl = 2000)).isEqualTo(1800)
        assertThat(dao.goalFor(200, defaultGoalMl = 2000)).isEqualTo(2000)
        assertThat(dao.goalFor(900, defaultGoalMl = 2000)).isEqualTo(2000)
    }

    @Test
    fun goalFor_withoutChanges_isTheDefault() = runTest {
        assertThat(dao.goalFor(100, defaultGoalMl = 2000)).isEqualTo(2000)
    }

    @Test
    fun observeGoalFor_followsChanges() = runTest {
        dao.observeGoalFor(100, defaultGoalMl = 2000).test {
            assertThat(awaitItem()).isEqualTo(2000)
            dao.upsertForDay(change(100, 3000))
            assertThat(awaitItem()).isEqualTo(3000)
        }
    }

    @Test
    fun changeOn_latestBefore_deleteOn() = runTest {
        dao.upsertForDay(change(100, 1800))
        dao.upsertForDay(change(200, 2000))

        assertThat(dao.changeOn(200)!!.goalMl).isEqualTo(2000)
        assertThat(dao.changeOn(150)).isNull()
        assertThat(dao.latestBefore(200)!!.goalMl).isEqualTo(1800)
        assertThat(dao.latestBefore(100)).isNull()
        dao.deleteOn(200)
        assertThat(dao.getAll().map { it.effectiveFromEpochDay }).containsExactly(100L)
    }

    @Test
    fun observeAll_isOldestFirst() = runTest {
        dao.upsertForDay(change(200, 2000))
        dao.upsertForDay(change(100, 1800))

        dao.observeAll().test {
            assertThat(awaitItem().map { it.effectiveFromEpochDay }).containsExactly(100L, 200L).inOrder()
        }
    }
}
