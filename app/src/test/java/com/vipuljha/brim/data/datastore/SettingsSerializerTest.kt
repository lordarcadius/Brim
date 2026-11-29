package com.vipuljha.brim.data.datastore

import androidx.datastore.core.CorruptionException
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.ActiveWindow
import com.vipuljha.brim.model.AlertSettings
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.NagSettings
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderSchedule
import com.vipuljha.brim.model.ThemeMode
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.VolumeUnit
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

class SettingsSerializerTest {
    private val everythingChanged = UserSettings(
        onboardingCompleted = true,
        glassSize = Volume(330),
        quickAddSizes = listOf(Volume(200), Volume(500)),
        unit = VolumeUnit.FL_OZ,
        schedule = ReminderSchedule(
            enabled = false,
            interval = Duration.ofMinutes(90),
            window = ActiveWindow(LocalTime.of(22, 0), LocalTime.of(6, 30)),
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
            resetOnDrink = false
        ),
        pause = PauseState.Until(Instant.parse("2026-11-29T15:30:00Z")),
        scheduleChangedAt = Instant.parse("2026-11-29T12:00:00Z"),
        alerts = AlertSettings(
            style = AlertStyle.STICKY_HEADS_UP,
            snoozeOptions = listOf(Duration.ofMinutes(10), Duration.ofMinutes(20)),
            defaultSnooze = Duration.ofMinutes(20),
            stickyRepost = true,
            rePeekInterval = Duration.ofMinutes(30),
            nag = NagSettings(enabled = true, interval = Duration.ofMinutes(20), rounds = 3, escalate = true),
            alarmSoundUri = "content://media/internal/audio/media/42",
            vibrate = false,
            alarmTimeout = Duration.ofMinutes(5)
        ),
        theme = ThemeMode.DARK,
        dynamicColor = true,
        lastCelebratedDay = LocalDate.of(2026, 11, 28)
    )

    private suspend fun write(settings: UserSettings): String =
        ByteArrayOutputStream().also { SettingsSerializer.writeTo(settings, it) }.toString(Charsets.UTF_8)

    private suspend fun read(json: String) = SettingsSerializer.readFrom(ByteArrayInputStream(json.toByteArray()))

    @Test
    fun defaultValue_isTheDefaultSettings() {
        assertThat(SettingsSerializer.defaultValue).isEqualTo(UserSettings())
    }

    @Test
    fun everySettingSurvivesARoundTrip() = runTest {
        assertThat(read(write(everythingChanged))).isEqualTo(everythingChanged)
        assertThat(read(write(UserSettings()))).isEqualTo(UserSettings())
    }

    @Test
    fun indefinitePauseSurvivesARoundTrip() = runTest {
        val paused = UserSettings(pause = PauseState.Indefinitely)

        assertThat(read(write(paused))).isEqualTo(paused)
    }

    @Test
    fun theFileCarriesASchemaVersion() = runTest {
        assertThat(write(UserSettings())).contains("\"schemaVersion\":1")
    }

    @Test
    fun missingFieldsTakeTheirDefaults_andUnknownFieldsAreIgnored() = runTest {
        val settings = read("""{"schemaVersion":1,"glassSizeMl":330,"addedInAFutureVersion":true}""")

        assertThat(settings).isEqualTo(UserSettings(glassSize = Volume(330)))
    }

    @Test
    fun unknownOrBrokenValuesFallBackToDefaults() = runTest {
        val settings = read(
            """{"alertStyle":"HOLOGRAM","theme":"NEON","unit":"CUPS","windowStart":"25:99",
               "glassSizeMl":-5,"quickAddSizesMl":[0],"intervalMinutes":0,"days":[9,1]}"""
        )

        assertThat(settings.alerts.style).isEqualTo(AlertStyle.HEADS_UP)
        assertThat(settings.theme).isEqualTo(ThemeMode.SYSTEM)
        assertThat(settings.unit).isEqualTo(VolumeUnit.ML)
        assertThat(settings.schedule.window.start).isEqualTo(LocalTime.of(8, 0))
        assertThat(settings.glassSize).isEqualTo(UserSettings().glassSize)
        assertThat(settings.quickAddSizes).isEqualTo(UserSettings().quickAddSizes)
        assertThat(settings.schedule.interval).isEqualTo(UserSettings().schedule.interval)
        assertThat(settings.schedule.days).containsExactly(DayOfWeek.MONDAY)
    }

    @Test
    fun unreadableJson_isReportedAsCorruption() {
        listOf("", "not json", "[1,2]", """{"glassSizeMl":"lots"}""").forEach { broken ->
            assertThrows(CorruptionException::class.java) { runBlocking { read(broken) } }
        }
    }
}
