package com.vipuljha.brim.data.repository

import androidx.room3.withWriteTransaction
import com.vipuljha.brim.data.database.BrimDatabase
import com.vipuljha.brim.data.database.GoalChangeDao
import com.vipuljha.brim.data.database.IntakeDao
import com.vipuljha.brim.data.database.ReminderEventDao
import com.vipuljha.brim.data.database.ReminderStatsRow
import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.TransactionRunner
import com.vipuljha.brim.model.DailyTotal
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.HourlyTotal
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.OutcomeBreakdown
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderStats
import com.vipuljha.brim.model.Volume
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToLong

private val defaultGoalMl = GoalChange.DEFAULT_GOAL.ml

class RoomIntakeRepository @Inject constructor(private val dao: IntakeDao) : IntakeRepository {
    override fun observeEntries(range: DateRange): Flow<List<IntakeEntry>> =
        dao.observeBetween(range.fromDay, range.toDay).map { rows -> rows.map { it.toModel() } }

    override fun observeAllEntries(): Flow<List<IntakeEntry>> =
        dao.observeAll().map { rows -> rows.map { it.toModel() } }

    override fun observeTotal(day: LocalDate): Flow<Volume> = dao.observeTotal(day.toEpochDay()).map(::Volume)

    override fun observeDailyProgress(range: DateRange?): Flow<List<DayProgress>> =
        dao.observeDailyTotalsWithGoal(range.fromDay, range.toDay, defaultGoalMl).map { rows ->
            rows.map { DayProgress(LocalDate.ofEpochDay(it.epochDay), Volume(it.totalMl), Volume(it.goalMl)) }
        }

    override fun observeDailyTotals(): Flow<List<DailyTotal>> = dao.observeDailyTotals().map { rows ->
        rows.map { DailyTotal(LocalDate.ofEpochDay(it.epochDay), Volume(it.totalMl)) }
    }

    override fun observeHourlyTotals(range: DateRange?): Flow<List<HourlyTotal>> =
        dao.observeHourlyTotals(range.fromDay, range.toDay).map { rows ->
            rows.map { HourlyTotal(it.hour, Volume(it.totalMl), it.count) }
        }

    override suspend fun get(id: Long): IntakeEntry? = dao.get(id)?.toModel()

    override suspend fun latest(): IntakeEntry? = dao.latest()?.toModel()

    override suspend fun add(entry: IntakeEntry): Long = dao.insert(entry.toEntity())

    override suspend fun update(entry: IntakeEntry) = dao.update(entry.toEntity())

    override suspend fun delete(id: Long) = dao.delete(id)
}

class RoomReminderEventRepository @Inject constructor(private val dao: ReminderEventDao) : ReminderEventRepository {
    override fun observeEvents(range: DateRange): Flow<List<ReminderEvent>> =
        dao.observeBetween(range.fromDay, range.toDay).map { rows -> rows.map { it.toModel() } }

    override fun observeAllEvents(): Flow<List<ReminderEvent>> =
        dao.observeAll().map { rows -> rows.map { it.toModel() } }

    override fun observeStats(range: DateRange?): Flow<ReminderStats> =
        dao.observeStats(range.fromDay, range.toDay).map(::toStats)

    private fun toStats(row: ReminderStatsRow) = ReminderStats(
        outcomes = OutcomeBreakdown(
            drank = row.drank,
            snoozed = row.snoozed,
            skipped = row.skipped,
            missed = row.missed,
            pending = row.pending
        ),
        averageResponseTime = row.averageResponseMillis?.let { Duration.ofMillis(it.roundToLong()) },
        averageSnoozesPerReminder = row.averageSnoozes
    )

    override suspend fun get(id: Long): ReminderEvent? = dao.get(id)?.toModel()

    override suspend fun latest(): ReminderEvent? = dao.latest()?.toModel()

    override suspend fun openEvent(): ReminderEvent? = dao.openEvent()?.toModel()

    override suspend fun add(event: ReminderEvent): Long = dao.insert(event.toEntity())

    override suspend fun update(event: ReminderEvent) = dao.update(event.toEntity())
}

class RoomGoalRepository @Inject constructor(private val dao: GoalChangeDao) : GoalRepository {
    override fun observeChanges(): Flow<List<GoalChange>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }

    override fun observeGoalFor(day: LocalDate): Flow<Volume> =
        dao.observeGoalFor(day.toEpochDay(), defaultGoalMl).map(::Volume)

    override suspend fun goalFor(day: LocalDate): Volume = Volume(dao.goalFor(day.toEpochDay(), defaultGoalMl))

    override suspend fun changeOn(day: LocalDate): GoalChange? = dao.changeOn(day.toEpochDay())?.toModel()

    override suspend fun latestBefore(day: LocalDate): GoalChange? = dao.latestBefore(day.toEpochDay())?.toModel()

    override suspend fun save(change: GoalChange) {
        dao.upsertForDay(change.toEntity().copy(id = 0))
    }

    override suspend fun deleteOn(day: LocalDate) = dao.deleteOn(day.toEpochDay())
}

class RoomTransactionRunner @Inject constructor(private val db: BrimDatabase) : TransactionRunner {
    override suspend fun <R> inTransaction(block: suspend () -> R): R = db.withWriteTransaction { block() }
}
