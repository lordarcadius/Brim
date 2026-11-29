package com.vipuljha.brim.data.backup

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.BackupProblem
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.ThemeMode
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.goalChange
import com.vipuljha.brim.testing.intakeEntry
import com.vipuljha.brim.testing.reminderEvent
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Test

class BackupCodecTest {
    private val contents = BackupContents(
        intakeEntries = listOf(
            intakeEntry(id = 1, ml = 250, timestamp = at(day(11, 28), 9)),
            intakeEntry(
                id = 2,
                ml = 330,
                timestamp = at(day(11, 29), 10, 2),
                source = IntakeSource.REMINDER,
                reminderEventId = 7,
                zone = ZoneId.of("Asia/Kolkata")
            )
        ),
        reminderEvents = listOf(
            reminderEvent(
                id = 7,
                firedAt = at(day(11, 29), 10),
                outcome = ReminderOutcome.DRANK,
                respondedAt = at(day(11, 29), 10, 2),
                snoozeCount = 1,
                style = AlertStyle.ALARM
            )
        ),
        goalChanges = listOf(goalChange(day(6, 12), 1800, id = 1), goalChange(day(9, 3), 2000, id = 2)),
        settings = UserSettings(onboardingCompleted = true, glassSize = Volume(330), theme = ThemeMode.DARK)
    )
    private val exportedAt = Instant.parse("2026-11-29T12:00:00Z")

    private fun encoded(): JsonObject = Json.parseToJsonElement(BackupCodec.encode(contents, exportedAt)).jsonObject

    /** Re-encodes the backup after changing one part of it. */
    private fun tampered(edit: (MutableMap<String, Any?>) -> Unit): String {
        val map: MutableMap<String, Any?> = encoded().toMutableMap()
        edit(map)
        return JsonObject(map.mapValues { (_, value) -> value as JsonElement }).toString()
    }

    private fun firstIntakeRow(change: (MutableMap<String, JsonElement>) -> Unit) = tampered { map ->
        val rows = encoded()["intakeEntries"]!!.jsonArray.map { it.jsonObject.toMutableMap() }
        change(rows[0])
        map["intakeEntries"] = JsonArray(rows.map(::JsonObject))
    }

    private fun rejection(json: String) = (BackupCodec.decode(json) as BackupDecodeResult.Invalid).problem

    @Test
    fun everythingSurvivesARoundTrip() {
        val decoded = BackupCodec.decode(BackupCodec.encode(contents, exportedAt))

        assertThat(decoded).isEqualTo(BackupDecodeResult.Valid(contents))
    }

    @Test
    fun theFileSaysWhatItIs() {
        val json = encoded()

        assertThat(json["format"]).isEqualTo(JsonPrimitive("brim-backup"))
        assertThat(json["version"]).isEqualTo(JsonPrimitive(1))
        assertThat(json["exportedAtUtc"]).isEqualTo(JsonPrimitive(exportedAt.toEpochMilli()))
        assertThat(json["settings"]!!.jsonObject["schemaVersion"]).isEqualTo(JsonPrimitive(1))
    }

    @Test
    fun anEmptyBackupIsValid() {
        val empty = BackupContents(emptyList(), emptyList(), emptyList(), UserSettings())

        assertThat(BackupCodec.decode(BackupCodec.encode(empty, exportedAt))).isEqualTo(BackupDecodeResult.Valid(empty))
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val json = tampered { it["addedLater"] = JsonPrimitive(true) }

        assertThat(BackupCodec.decode(json)).isInstanceOf(BackupDecodeResult.Valid::class.java)
    }

    @Test
    fun foreignFilesAreRejected() {
        listOf(
            "",
            "hello",
            "[1, 2, 3]",
            "42",
            """{"name":"some other app","items":[]}""",
            buildJsonObject { put("format", JsonPrimitive("not-brim")) }.toString(),
            tampered { it["format"] = JsonPrimitive(1) }
        ).forEach { json ->
            assertThat(rejection(json)).isEqualTo(BackupProblem.NOT_A_BRIM_BACKUP)
        }
    }

    @Test
    fun backupsFromANewerVersionAreRejected() {
        assertThat(rejection(tampered { it["version"] = JsonPrimitive(2) })).isEqualTo(BackupProblem.NEWER_VERSION)
    }

    @Test
    fun brokenBackupsAreRejectedAsDamaged() {
        listOf(
            tampered { it["version"] = JsonPrimitive(0) },
            tampered { it["version"] = JsonPrimitive("one") },
            tampered { it.remove("intakeEntries") },
            firstIntakeRow { it["amountMl"] = JsonPrimitive(-250) },
            firstIntakeRow { it["source"] = JsonPrimitive("TELEPATHY") },
            firstIntakeRow { it["zoneId"] = JsonPrimitive("Mars/Olympus") },
            firstIntakeRow { it["id"] = JsonPrimitive(2) },
            firstIntakeRow { it["reminderEventId"] = JsonPrimitive(99) },
            firstIntakeRow { it.remove("timestampUtc") }
        ).forEach { json ->
            assertThat(rejection(json)).isEqualTo(BackupProblem.DAMAGED)
        }
    }

    @Test
    fun brokenRemindersAndGoalsAreRejectedAsDamaged() {
        val badOutcome = tampered { map ->
            val rows = encoded()["reminderEvents"]!!.jsonArray.map { it.jsonObject.toMutableMap() }
            rows[0]["outcome"] = JsonPrimitive("MAYBE")
            map["reminderEvents"] = JsonArray(rows.map(::JsonObject))
        }
        val sameDayGoals = tampered { map ->
            val rows = encoded()["goalChanges"]!!.jsonArray.map { it.jsonObject.toMutableMap() }
            rows[1]["effectiveFromEpochDay"] = rows[0]["effectiveFromEpochDay"]!!
            map["goalChanges"] = JsonArray(rows.map(::JsonObject))
        }
        val zeroGoal = tampered { map ->
            val rows = encoded()["goalChanges"]!!.jsonArray.map { it.jsonObject.toMutableMap() }
            rows[0]["goalMl"] = JsonPrimitive(0)
            map["goalChanges"] = JsonArray(rows.map(::JsonObject))
        }

        listOf(badOutcome, sameDayGoals, zeroGoal).forEach { json ->
            assertThat(rejection(json)).isEqualTo(BackupProblem.DAMAGED)
        }
    }
}
