package com.vipuljha.brim.data.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

// The goal for a day: the latest change on or before it, else the first change, else the default.
private const val GOAL_FOR_DAY_SQL = """
    COALESCE(
        (SELECT g.goal_ml FROM goal_change g WHERE g.effective_from_epoch_day <= :day
            ORDER BY g.effective_from_epoch_day DESC LIMIT 1),
        (SELECT g.goal_ml FROM goal_change g ORDER BY g.effective_from_epoch_day LIMIT 1),
        :defaultGoalMl
    )
"""

@Dao
interface IntakeDao {
    @Insert
    suspend fun insert(entry: IntakeEntryEntity): Long

    @Insert
    suspend fun insertAll(entries: List<IntakeEntryEntity>)

    @Update
    suspend fun update(entry: IntakeEntryEntity)

    @Query("DELETE FROM intake_entry WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM intake_entry")
    suspend fun deleteAll()

    @Query("SELECT * FROM intake_entry WHERE id = :id")
    suspend fun get(id: Long): IntakeEntryEntity?

    @Query("SELECT * FROM intake_entry ORDER BY timestamp_utc DESC, id DESC LIMIT 1")
    suspend fun latest(): IntakeEntryEntity?

    @Query("SELECT * FROM intake_entry ORDER BY id")
    suspend fun getAll(): List<IntakeEntryEntity>

    @Query(
        "SELECT * FROM intake_entry WHERE local_epoch_day BETWEEN :fromDay AND :toDay ORDER BY timestamp_utc, id"
    )
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<IntakeEntryEntity>>

    @Query("SELECT * FROM intake_entry ORDER BY timestamp_utc DESC, id DESC")
    fun observeAll(): Flow<List<IntakeEntryEntity>>

    @Query("SELECT COALESCE(SUM(amount_ml), 0) FROM intake_entry WHERE local_epoch_day = :day")
    fun observeTotal(day: Long): Flow<Int>

    @Query(
        """
        SELECT local_epoch_day AS epochDay, SUM(amount_ml) AS totalMl FROM intake_entry
        GROUP BY local_epoch_day ORDER BY local_epoch_day
        """
    )
    fun observeDailyTotals(): Flow<List<DailyTotalRow>>

    @Query(
        """
        SELECT d.epochDay AS epochDay, d.totalMl AS totalMl, COALESCE(
            (SELECT g.goal_ml FROM goal_change g WHERE g.effective_from_epoch_day <= d.epochDay
                ORDER BY g.effective_from_epoch_day DESC LIMIT 1),
            (SELECT g.goal_ml FROM goal_change g ORDER BY g.effective_from_epoch_day LIMIT 1),
            :defaultGoalMl
        ) AS goalMl
        FROM (
            SELECT local_epoch_day AS epochDay, SUM(amount_ml) AS totalMl FROM intake_entry
            WHERE local_epoch_day BETWEEN :fromDay AND :toDay GROUP BY local_epoch_day
        ) AS d
        ORDER BY d.epochDay
        """
    )
    fun observeDailyTotalsWithGoal(fromDay: Long, toDay: Long, defaultGoalMl: Int): Flow<List<DailyGoalRow>>

    @Query(
        """
        SELECT local_minute_of_day / 60 AS hour, SUM(amount_ml) AS totalMl, COUNT(*) AS count FROM intake_entry
        WHERE local_epoch_day BETWEEN :fromDay AND :toDay GROUP BY local_minute_of_day / 60 ORDER BY hour
        """
    )
    fun observeHourlyTotals(fromDay: Long, toDay: Long): Flow<List<HourlyTotalRow>>
}

@Dao
interface ReminderEventDao {
    @Insert
    suspend fun insert(event: ReminderEventEntity): Long

    @Insert
    suspend fun insertAll(events: List<ReminderEventEntity>)

    @Update
    suspend fun update(event: ReminderEventEntity)

    @Query("DELETE FROM reminder_event")
    suspend fun deleteAll()

    @Query("SELECT * FROM reminder_event WHERE id = :id")
    suspend fun get(id: Long): ReminderEventEntity?

    @Query("SELECT * FROM reminder_event ORDER BY fired_at_utc DESC, id DESC LIMIT 1")
    suspend fun latest(): ReminderEventEntity?

    @Query(
        """
        SELECT * FROM reminder_event
        WHERE outcome = 'PENDING' OR (outcome = 'SNOOZED' AND snoozed_until_utc IS NOT NULL)
        ORDER BY fired_at_utc DESC, id DESC LIMIT 1
        """
    )
    suspend fun openEvent(): ReminderEventEntity?

    @Query("SELECT * FROM reminder_event ORDER BY id")
    suspend fun getAll(): List<ReminderEventEntity>

    @Query(
        "SELECT * FROM reminder_event WHERE local_epoch_day BETWEEN :fromDay AND :toDay ORDER BY fired_at_utc, id"
    )
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<ReminderEventEntity>>

    @Query("SELECT * FROM reminder_event ORDER BY fired_at_utc DESC, id DESC")
    fun observeAll(): Flow<List<ReminderEventEntity>>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN outcome = 'DRANK' THEN 1 ELSE 0 END), 0) AS drank,
            COALESCE(SUM(CASE WHEN outcome = 'SNOOZED' THEN 1 ELSE 0 END), 0) AS snoozed,
            COALESCE(SUM(CASE WHEN outcome = 'SKIPPED' THEN 1 ELSE 0 END), 0) AS skipped,
            COALESCE(SUM(CASE WHEN outcome = 'MISSED' THEN 1 ELSE 0 END), 0) AS missed,
            COALESCE(SUM(CASE WHEN outcome = 'PENDING' THEN 1 ELSE 0 END), 0) AS pending,
            AVG(CASE WHEN responded_at_utc IS NOT NULL THEN responded_at_utc - fired_at_utc END)
                AS averageResponseMillis,
            AVG(snooze_count) AS averageSnoozes
        FROM reminder_event WHERE local_epoch_day BETWEEN :fromDay AND :toDay
        """
    )
    fun observeStats(fromDay: Long, toDay: Long): Flow<ReminderStatsRow>
}

@Dao
interface GoalChangeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertForDay(change: GoalChangeEntity): Long

    @Insert
    suspend fun insertAll(changes: List<GoalChangeEntity>)

    @Query("DELETE FROM goal_change WHERE effective_from_epoch_day = :day")
    suspend fun deleteOn(day: Long)

    @Query("DELETE FROM goal_change")
    suspend fun deleteAll()

    @Query("SELECT * FROM goal_change ORDER BY effective_from_epoch_day")
    suspend fun getAll(): List<GoalChangeEntity>

    @Query("SELECT * FROM goal_change ORDER BY effective_from_epoch_day")
    fun observeAll(): Flow<List<GoalChangeEntity>>

    @Query("SELECT * FROM goal_change WHERE effective_from_epoch_day = :day")
    suspend fun changeOn(day: Long): GoalChangeEntity?

    @Query(
        """
        SELECT * FROM goal_change WHERE effective_from_epoch_day < :day
        ORDER BY effective_from_epoch_day DESC LIMIT 1
        """
    )
    suspend fun latestBefore(day: Long): GoalChangeEntity?

    @Query("SELECT $GOAL_FOR_DAY_SQL")
    suspend fun goalFor(day: Long, defaultGoalMl: Int): Int

    @Query("SELECT $GOAL_FOR_DAY_SQL")
    fun observeGoalFor(day: Long, defaultGoalMl: Int): Flow<Int>
}
