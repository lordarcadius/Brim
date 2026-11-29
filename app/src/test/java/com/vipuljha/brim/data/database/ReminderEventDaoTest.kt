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
class ReminderEventDaoTest {
    private val db = inMemoryDatabase()
    private val dao = db.reminderEventDao()
    private val intake = db.intakeDao()

    @After
    fun close() = db.close()

    private fun event(
        outcome: String = "PENDING",
        day: Long = 100,
        firedAt: Long = day * 86_400_000 + 36_000_000,
        respondedAt: Long? = null,
        snoozes: Int = 0,
        snoozedUntil: Long? = null
    ) = ReminderEventEntity(
        scheduledAtUtc = firedAt,
        firedAtUtc = firedAt,
        alertStyle = "HEADS_UP",
        outcome = outcome,
        respondedAtUtc = respondedAt,
        snoozeCount = snoozes,
        escalationLevel = 0,
        nagRound = 0,
        repostCount = 0,
        lastAlertedAtUtc = firedAt,
        snoozedUntilUtc = snoozedUntil,
        zoneId = "UTC",
        localEpochDay = day,
        localMinuteOfDay = 600
    )

    @Test
    fun insertGetUpdate() = runTest {
        val id = dao.insert(event())

        dao.update(dao.get(id)!!.copy(outcome = "DRANK", respondedAtUtc = 5))

        assertThat(dao.get(id)!!.outcome).isEqualTo("DRANK")
        assertThat(dao.get(id)!!.respondedAtUtc).isEqualTo(5)
    }

    @Test
    fun latest_isTheLastFired() = runTest {
        dao.insert(event(firedAt = 2_000))
        dao.insert(event(firedAt = 3_000, outcome = "MISSED"))
        dao.insert(event(firedAt = 1_000))

        assertThat(dao.latest()!!.firedAtUtc).isEqualTo(3_000)
    }

    @Test
    fun openEvent_isTheNewestPendingOrWaitingSnooze() = runTest {
        dao.insert(event(firedAt = 1_000, outcome = "PENDING"))
        dao.insert(event(firedAt = 2_000, outcome = "SNOOZED", snoozedUntil = 9_000))
        dao.insert(event(firedAt = 3_000, outcome = "SNOOZED", snoozedUntil = null))
        dao.insert(event(firedAt = 4_000, outcome = "DRANK"))

        assertThat(dao.openEvent()!!.firedAtUtc).isEqualTo(2_000)
    }

    @Test
    fun openEvent_isNullWhenAllAreClosed() = runTest {
        dao.insert(event(outcome = "MISSED"))

        assertThat(dao.openEvent()).isNull()
    }

    @Test
    fun observeBetween_oldestFirst() = runTest {
        dao.insert(event(day = 100, firedAt = 2_000))
        dao.insert(event(day = 100, firedAt = 1_000))
        dao.insert(event(day = 103, firedAt = 9_000))

        dao.observeBetween(100, 101).test {
            assertThat(awaitItem().map { it.firedAtUtc }).containsExactly(1_000L, 2_000L).inOrder()
        }
        dao.observeAll().test {
            assertThat(awaitItem().map { it.firedAtUtc }).containsExactly(9_000L, 2_000L, 1_000L).inOrder()
        }
    }

    @Test
    fun stats_countOutcomesAndAverageResponseAndSnoozes() = runTest {
        dao.insert(event(outcome = "DRANK", firedAt = 0, respondedAt = 120_000, snoozes = 1))
        dao.insert(event(outcome = "DRANK", firedAt = 0, respondedAt = 360_000))
        dao.insert(event(outcome = "SNOOZED", firedAt = 0, respondedAt = 60_000, snoozes = 2))
        dao.insert(event(outcome = "SKIPPED", firedAt = 0, respondedAt = 0))
        dao.insert(event(outcome = "MISSED"))
        dao.insert(event(outcome = "PENDING"))
        dao.insert(event(outcome = "MISSED", day = 300))

        dao.observeStats(fromDay = 100, toDay = 100).test {
            val stats = awaitItem()
            assertThat(stats.drank).isEqualTo(2)
            assertThat(stats.snoozed).isEqualTo(1)
            assertThat(stats.skipped).isEqualTo(1)
            assertThat(stats.missed).isEqualTo(1)
            assertThat(stats.pending).isEqualTo(1)
            assertThat(stats.averageResponseMillis).isEqualTo(135_000.0)
            assertThat(stats.averageSnoozes).isEqualTo(0.5)
        }
    }

    @Test
    fun stats_forARangeWithoutReminders_areEmpty() = runTest {
        dao.observeStats(fromDay = 0, toDay = 10).test {
            assertThat(awaitItem()).isEqualTo(ReminderStatsRow(0, 0, 0, 0, 0, null, null))
        }
    }

    @Test
    fun deletingAReminder_keepsItsDrinkButUnlinksIt() = runTest {
        val eventId = dao.insert(event())
        val entryId = intake.insert(
            IntakeEntryEntity(
                amountMl = 250,
                timestampUtc = 0,
                zoneId = "UTC",
                localEpochDay = 100,
                localMinuteOfDay = 600,
                source = "REMINDER",
                reminderEventId = eventId
            )
        )

        dao.deleteAll()

        assertThat(intake.get(entryId)!!.reminderEventId).isNull()
    }
}
