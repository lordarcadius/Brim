package com.vipuljha.brim.data.backup

import com.vipuljha.brim.data.datastore.SettingsDocument
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.BackupProblem
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

data class BackupContents(
    val intakeEntries: List<IntakeEntry>,
    val reminderEvents: List<ReminderEvent>,
    val goalChanges: List<GoalChange>,
    val settings: UserSettings
)

sealed interface BackupDecodeResult {
    data class Valid(val contents: BackupContents) : BackupDecodeResult

    data class Invalid(val problem: BackupProblem) : BackupDecodeResult
}

/**
 * Reads and writes Brim's backup file: one JSON object marked `"format": "brim-backup"` with a
 * version, every table and the settings. Local days are not stored; they're recomputed from each
 * row's time and zone on import, so a backup can't bring in inconsistent days.
 */
object BackupCodec {
    const val FORMAT = "brim-backup"
    const val CURRENT_VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(contents: BackupContents, exportedAt: Instant): String = json.encodeToString(
        BackupDocument(
            format = FORMAT,
            version = CURRENT_VERSION,
            exportedAtUtc = exportedAt.toEpochMilli(),
            intakeEntries = contents.intakeEntries.map(IntakeRow::from),
            reminderEvents = contents.reminderEvents.map(EventRow::from),
            goalChanges = contents.goalChanges.map(GoalRow::from),
            settings = SettingsDocument.from(contents.settings)
        )
    )

    fun decode(text: String): BackupDecodeResult {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject
            ?: return BackupDecodeResult.Invalid(BackupProblem.NOT_A_BRIM_BACKUP)
        val format = (root["format"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (format != FORMAT) return BackupDecodeResult.Invalid(BackupProblem.NOT_A_BRIM_BACKUP)
        val version = (root["version"] as? JsonPrimitive)?.intOrNull
        return when {
            version == null || version < 1 -> BackupDecodeResult.Invalid(BackupProblem.DAMAGED)

            version > CURRENT_VERSION -> BackupDecodeResult.Invalid(BackupProblem.NEWER_VERSION)

            else -> try {
                BackupDecodeResult.Valid(json.decodeFromJsonElement(BackupDocument.serializer(), root).toContents())
            } catch (_: SerializationException) {
                BackupDecodeResult.Invalid(BackupProblem.DAMAGED)
            } catch (_: IllegalArgumentException) {
                BackupDecodeResult.Invalid(BackupProblem.DAMAGED)
            } catch (_: DateTimeException) {
                BackupDecodeResult.Invalid(BackupProblem.DAMAGED)
            }
        }
    }

    private fun BackupDocument.toContents(): BackupContents {
        requireUniquePositive(intakeEntries.map { it.id }, "drink")
        requireUniquePositive(reminderEvents.map { it.id }, "reminder")
        requireUniquePositive(goalChanges.map { it.id }, "goal")
        require(goalChanges.map { it.effectiveFromEpochDay }.toSet().size == goalChanges.size) {
            "two goal changes start on the same day"
        }
        val eventIds = reminderEvents.map { it.id }.toSet()
        intakeEntries.forEach { row ->
            require(row.reminderEventId == null || row.reminderEventId in eventIds) {
                "drink ${row.id} links to a missing reminder"
            }
        }
        return BackupContents(
            intakeEntries = intakeEntries.map { it.toModel() },
            reminderEvents = reminderEvents.map { it.toModel() },
            goalChanges = goalChanges.map { it.toModel() },
            settings = settings.toSettings()
        )
    }

    private fun requireUniquePositive(ids: List<Long>, what: String) {
        require(ids.all { it > 0 } && ids.toSet().size == ids.size) { "$what ids must be positive and unique" }
    }

    private fun IntakeRow.toModel(): IntakeEntry {
        require(amountMl > 0) { "drink $id has no amount" }
        return IntakeEntry(
            id = id,
            amount = Volume(amountMl),
            timestamp = Instant.ofEpochMilli(timestampUtc),
            zone = ZoneId.of(zoneId),
            source = IntakeSource.valueOf(source),
            reminderEventId = reminderEventId
        )
    }

    private fun EventRow.toModel(): ReminderEvent {
        require(listOf(snoozeCount, escalationLevel, nagRound, repostCount).all { it >= 0 }) {
            "reminder $id has negative counters"
        }
        return ReminderEvent(
            id = id,
            scheduledAt = Instant.ofEpochMilli(scheduledAtUtc),
            firedAt = Instant.ofEpochMilli(firedAtUtc),
            alertStyle = AlertStyle.valueOf(alertStyle),
            outcome = ReminderOutcome.valueOf(outcome),
            respondedAt = respondedAtUtc?.let(Instant::ofEpochMilli),
            snoozeCount = snoozeCount,
            escalationLevel = escalationLevel,
            nagRound = nagRound,
            repostCount = repostCount,
            lastAlertedAt = lastAlertedAtUtc?.let(Instant::ofEpochMilli),
            snoozedUntil = snoozedUntilUtc?.let(Instant::ofEpochMilli),
            zone = ZoneId.of(zoneId)
        )
    }

    private fun GoalRow.toModel(): GoalChange {
        require(goalMl > 0) { "goal $id is not positive" }
        return GoalChange(
            id = id,
            effectiveFrom = LocalDate.ofEpochDay(effectiveFromEpochDay),
            goal = Volume(goalMl),
            changedAt = Instant.ofEpochMilli(changedAtUtc)
        )
    }
}
