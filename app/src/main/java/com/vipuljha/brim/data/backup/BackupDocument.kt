package com.vipuljha.brim.data.backup

import com.vipuljha.brim.data.datastore.SettingsDocument
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.ReminderEvent
import kotlinx.serialization.Serializable

/** Version 1 of the backup file. Lists and settings are required; a file without them is damaged. */
@Serializable
internal data class BackupDocument(
    val format: String,
    val version: Int,
    val exportedAtUtc: Long,
    val intakeEntries: List<IntakeRow>,
    val reminderEvents: List<EventRow>,
    val goalChanges: List<GoalRow>,
    val settings: SettingsDocument
)

@Serializable
internal data class IntakeRow(
    val id: Long,
    val amountMl: Int,
    val timestampUtc: Long,
    val zoneId: String,
    val source: String,
    val reminderEventId: Long? = null
) {
    companion object {
        fun from(entry: IntakeEntry) = IntakeRow(
            id = entry.id,
            amountMl = entry.amount.ml,
            timestampUtc = entry.timestamp.toEpochMilli(),
            zoneId = entry.zone.id,
            source = entry.source.name,
            reminderEventId = entry.reminderEventId
        )
    }
}

@Serializable
internal data class EventRow(
    val id: Long,
    val scheduledAtUtc: Long,
    val firedAtUtc: Long,
    val alertStyle: String,
    val outcome: String,
    val respondedAtUtc: Long? = null,
    val snoozeCount: Int,
    val escalationLevel: Int,
    val nagRound: Int,
    val repostCount: Int,
    val lastAlertedAtUtc: Long? = null,
    val snoozedUntilUtc: Long? = null,
    val zoneId: String
) {
    companion object {
        fun from(event: ReminderEvent) = EventRow(
            id = event.id,
            scheduledAtUtc = event.scheduledAt.toEpochMilli(),
            firedAtUtc = event.firedAt.toEpochMilli(),
            alertStyle = event.alertStyle.name,
            outcome = event.outcome.name,
            respondedAtUtc = event.respondedAt?.toEpochMilli(),
            snoozeCount = event.snoozeCount,
            escalationLevel = event.escalationLevel,
            nagRound = event.nagRound,
            repostCount = event.repostCount,
            lastAlertedAtUtc = event.lastAlertedAt?.toEpochMilli(),
            snoozedUntilUtc = event.snoozedUntil?.toEpochMilli(),
            zoneId = event.zone.id
        )
    }
}

@Serializable
internal data class GoalRow(val id: Long, val effectiveFromEpochDay: Long, val goalMl: Int, val changedAtUtc: Long) {
    companion object {
        fun from(change: GoalChange) = GoalRow(
            id = change.id,
            effectiveFromEpochDay = change.effectiveFrom.toEpochDay(),
            goalMl = change.goal.ml,
            changedAtUtc = change.changedAt.toEpochMilli()
        )
    }
}
