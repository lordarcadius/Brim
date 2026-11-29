package com.vipuljha.brim.data.database

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

// Instants are UTC epoch millis. The local day and minute are fixed at write time so daily and
// hourly aggregates are plain GROUP BYs. Enums are stored by name.

@Entity(
    tableName = "intake_entry",
    foreignKeys = [
        ForeignKey(
            entity = ReminderEventEntity::class,
            parentColumns = ["id"],
            childColumns = ["reminder_event_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("local_epoch_day"), Index("timestamp_utc"), Index("reminder_event_id")]
)
data class IntakeEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "amount_ml") val amountMl: Int,
    @ColumnInfo(name = "timestamp_utc") val timestampUtc: Long,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    @ColumnInfo(name = "local_epoch_day") val localEpochDay: Long,
    @ColumnInfo(name = "local_minute_of_day") val localMinuteOfDay: Int,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "reminder_event_id") val reminderEventId: Long?
)

@Entity(
    tableName = "reminder_event",
    indices = [Index("local_epoch_day"), Index("scheduled_at_utc"), Index("outcome")]
)
data class ReminderEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "scheduled_at_utc") val scheduledAtUtc: Long,
    @ColumnInfo(name = "fired_at_utc") val firedAtUtc: Long,
    @ColumnInfo(name = "alert_style") val alertStyle: String,
    @ColumnInfo(name = "outcome") val outcome: String,
    @ColumnInfo(name = "responded_at_utc") val respondedAtUtc: Long?,
    @ColumnInfo(name = "snooze_count") val snoozeCount: Int,
    @ColumnInfo(name = "escalation_level") val escalationLevel: Int,
    @ColumnInfo(name = "nag_round") val nagRound: Int,
    @ColumnInfo(name = "repost_count") val repostCount: Int,
    @ColumnInfo(name = "last_alerted_at_utc") val lastAlertedAtUtc: Long?,
    @ColumnInfo(name = "snoozed_until_utc") val snoozedUntilUtc: Long?,
    @ColumnInfo(name = "zone_id") val zoneId: String,
    @ColumnInfo(name = "local_epoch_day") val localEpochDay: Long,
    @ColumnInfo(name = "local_minute_of_day") val localMinuteOfDay: Int
)

@Entity(
    tableName = "goal_change",
    indices = [Index(value = ["effective_from_epoch_day"], unique = true)]
)
data class GoalChangeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "effective_from_epoch_day") val effectiveFromEpochDay: Long,
    @ColumnInfo(name = "goal_ml") val goalMl: Int,
    @ColumnInfo(name = "changed_at_utc") val changedAtUtc: Long
)

data class DailyTotalRow(val epochDay: Long, val totalMl: Int)

data class DailyGoalRow(val epochDay: Long, val totalMl: Int, val goalMl: Int)

data class HourlyTotalRow(val hour: Int, val totalMl: Int, val count: Int)

data class ReminderStatsRow(
    val drank: Int,
    val snoozed: Int,
    val skipped: Int,
    val missed: Int,
    val pending: Int,
    val averageResponseMillis: Double?,
    val averageSnoozes: Double?
)
