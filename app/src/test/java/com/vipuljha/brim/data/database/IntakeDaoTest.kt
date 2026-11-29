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
class IntakeDaoTest {
    private val db = inMemoryDatabase()
    private val dao = db.intakeDao()
    private val goals = db.goalChangeDao()

    @After
    fun close() = db.close()

    private fun entry(ml: Int, day: Long, minute: Int = 600, timestamp: Long = day * 86_400_000 + minute * 60_000L) =
        IntakeEntryEntity(
            amountMl = ml,
            timestampUtc = timestamp,
            zoneId = "UTC",
            localEpochDay = day,
            localMinuteOfDay = minute,
            source = "MANUAL",
            reminderEventId = null
        )

    @Test
    fun insertGetUpdateDelete() = runTest {
        val id = dao.insert(entry(250, day = 100))

        assertThat(dao.get(id)!!.amountMl).isEqualTo(250)
        dao.update(dao.get(id)!!.copy(amountMl = 330))
        assertThat(dao.get(id)!!.amountMl).isEqualTo(330)
        dao.delete(id)
        assertThat(dao.get(id)).isNull()
    }

    @Test
    fun latest_isTheMostRecentDrink() = runTest {
        dao.insert(entry(100, day = 100, minute = 900))
        dao.insert(entry(200, day = 101, minute = 60))
        dao.insert(entry(300, day = 100, minute = 1000))

        assertThat(dao.latest()!!.amountMl).isEqualTo(200)
    }

    @Test
    fun observeBetween_returnsTheDaysInRange_oldestFirst() = runTest {
        dao.insert(entry(1, day = 99))
        dao.insert(entry(2, day = 100, minute = 700))
        dao.insert(entry(3, day = 100, minute = 600))
        dao.insert(entry(4, day = 101))
        dao.insert(entry(5, day = 102))

        dao.observeBetween(100, 101).test {
            assertThat(awaitItem().map { it.amountMl }).containsExactly(3, 2, 4).inOrder()
        }
        dao.observeAll().test {
            assertThat(awaitItem().map { it.amountMl }).containsExactly(5, 4, 2, 3, 1).inOrder()
        }
    }

    @Test
    fun observeTotal_sumsOneDay_andUpdatesLive() = runTest {
        dao.insert(entry(250, day = 100))
        dao.insert(entry(500, day = 101))

        dao.observeTotal(100).test {
            assertThat(awaitItem()).isEqualTo(250)
            dao.insert(entry(330, day = 100))
            assertThat(awaitItem()).isEqualTo(580)
        }
        dao.observeTotal(5).test {
            assertThat(awaitItem()).isEqualTo(0)
        }
    }

    @Test
    fun dailyTotals_groupByLocalDay() = runTest {
        dao.insert(entry(250, day = 100))
        dao.insert(entry(500, day = 100))
        dao.insert(entry(300, day = 102))

        dao.observeDailyTotals().test {
            assertThat(awaitItem()).containsExactly(DailyTotalRow(100, 750), DailyTotalRow(102, 300)).inOrder()
        }
    }

    @Test
    fun dailyTotalsWithGoal_useTheGoalInEffectEachDay() = runTest {
        goals.upsertForDay(GoalChangeEntity(effectiveFromEpochDay = 100, goalMl = 1800, changedAtUtc = 0))
        goals.upsertForDay(GoalChangeEntity(effectiveFromEpochDay = 102, goalMl = 2200, changedAtUtc = 0))
        dao.insert(entry(1000, day = 99))
        dao.insert(entry(2000, day = 101))
        dao.insert(entry(2500, day = 102))
        dao.insert(entry(700, day = 110))

        dao.observeDailyTotalsWithGoal(fromDay = 99, toDay = 105, defaultGoalMl = 2000).test {
            assertThat(awaitItem()).containsExactly(
                DailyGoalRow(99, 1000, 1800),
                DailyGoalRow(101, 2000, 1800),
                DailyGoalRow(102, 2500, 2200)
            ).inOrder()
        }
    }

    @Test
    fun dailyTotalsWithGoal_fallBackToTheDefaultGoal_andFollowGoalChanges() = runTest {
        dao.insert(entry(1000, day = 100))

        dao.observeDailyTotalsWithGoal(fromDay = 0, toDay = 200, defaultGoalMl = 2000).test {
            assertThat(awaitItem().single().goalMl).isEqualTo(2000)
            goals.upsertForDay(GoalChangeEntity(effectiveFromEpochDay = 50, goalMl = 2600, changedAtUtc = 0))
            assertThat(awaitItem().single().goalMl).isEqualTo(2600)
        }
    }

    @Test
    fun hourlyTotals_groupByLocalHour() = runTest {
        dao.insert(entry(250, day = 100, minute = 9 * 60 + 5))
        dao.insert(entry(250, day = 100, minute = 9 * 60 + 55))
        dao.insert(entry(500, day = 101, minute = 15 * 60))
        dao.insert(entry(999, day = 120, minute = 15 * 60))

        dao.observeHourlyTotals(fromDay = 100, toDay = 101).test {
            assertThat(awaitItem()).containsExactly(HourlyTotalRow(9, 500, 2), HourlyTotalRow(15, 500, 1)).inOrder()
        }
    }

    @Test
    fun getAll_insertAll_deleteAll() = runTest {
        dao.insertAll(listOf(entry(1, day = 1).copy(id = 10), entry(2, day = 2).copy(id = 20)))

        assertThat(dao.getAll().map { it.id }).containsExactly(10L, 20L).inOrder()
        dao.deleteAll()
        assertThat(dao.getAll()).isEmpty()
    }
}
