package com.vipuljha.brim.data.datastore

import com.vipuljha.brim.model.ActiveWindow
import com.vipuljha.brim.model.AlertSettings
import com.vipuljha.brim.model.NagSettings
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderSchedule
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.Serializable

private val defaults = UserSettings()

/**
 * The stored JSON shape of [UserSettings]. Every field has a default, so files written by older
 * versions still load; values that no longer make sense fall back to the defaults when mapped.
 */
@Serializable
data class SettingsDocument(
    val schemaVersion: Int = CURRENT_VERSION,
    val onboardingCompleted: Boolean = defaults.onboardingCompleted,
    val glassSizeMl: Int = defaults.glassSize.ml,
    val quickAddSizesMl: List<Int> = defaults.quickAddSizes.map { it.ml },
    val unit: String = defaults.unit.name,
    val remindersEnabled: Boolean = defaults.schedule.enabled,
    val intervalMinutes: Long = defaults.schedule.interval.toMinutes(),
    val windowStart: String = defaults.schedule.window.start.toString(),
    val windowEnd: String = defaults.schedule.window.end.toString(),
    val days: List<Int> = defaults.schedule.days.map { it.value }.sorted(),
    val resetOnDrink: Boolean = defaults.schedule.resetOnDrink,
    val pausedUntilUtc: Long? = null,
    val pausedIndefinitely: Boolean = false,
    val scheduleChangedAtUtc: Long? = null,
    val alertStyle: String = defaults.alerts.style.name,
    val snoozeOptionsMinutes: List<Long> = defaults.alerts.snoozeOptions.map { it.toMinutes() },
    val defaultSnoozeMinutes: Long = defaults.alerts.defaultSnooze.toMinutes(),
    val stickyRepost: Boolean = defaults.alerts.stickyRepost,
    val rePeekIntervalMinutes: Long = defaults.alerts.rePeekInterval.toMinutes(),
    val nagEnabled: Boolean = defaults.alerts.nag.enabled,
    val nagIntervalMinutes: Long = defaults.alerts.nag.interval.toMinutes(),
    val nagRounds: Int = defaults.alerts.nag.rounds,
    val nagEscalate: Boolean = defaults.alerts.nag.escalate,
    val alarmSoundUri: String? = defaults.alerts.alarmSoundUri,
    val vibrate: Boolean = defaults.alerts.vibrate,
    val alarmTimeoutMinutes: Long = defaults.alerts.alarmTimeout.toMinutes(),
    val theme: String = defaults.theme.name,
    val dynamicColor: Boolean = defaults.dynamicColor,
    val lastCelebratedEpochDay: Long? = null
) {
    fun toSettings() = UserSettings(
        onboardingCompleted = onboardingCompleted,
        glassSize = glassSizeMl.toVolumeOr(defaults.glassSize),
        quickAddSizes = quickAddSizesMl.filter { it > 0 }.map(::Volume).ifEmpty { defaults.quickAddSizes },
        unit = enumOr(unit, defaults.unit),
        schedule = ReminderSchedule(
            enabled = remindersEnabled,
            interval = intervalMinutes.toMinutesOr(defaults.schedule.interval),
            window = ActiveWindow(
                start = windowStart.toTimeOr(defaults.schedule.window.start),
                end = windowEnd.toTimeOr(defaults.schedule.window.end)
            ),
            days = days.filter { it in 1..7 }.map(DayOfWeek::of).toSet(),
            resetOnDrink = resetOnDrink
        ),
        pause = when {
            pausedIndefinitely -> PauseState.Indefinitely
            pausedUntilUtc != null -> PauseState.Until(Instant.ofEpochMilli(pausedUntilUtc))
            else -> PauseState.None
        },
        scheduleChangedAt = scheduleChangedAtUtc?.let(Instant::ofEpochMilli),
        alerts = AlertSettings(
            style = enumOr(alertStyle, defaults.alerts.style),
            snoozeOptions = snoozeOptionsMinutes.filter { it > 0 }.map(Duration::ofMinutes)
                .ifEmpty { defaults.alerts.snoozeOptions },
            defaultSnooze = defaultSnoozeMinutes.toMinutesOr(defaults.alerts.defaultSnooze),
            stickyRepost = stickyRepost,
            rePeekInterval = rePeekIntervalMinutes.toMinutesOr(defaults.alerts.rePeekInterval),
            nag = NagSettings(
                enabled = nagEnabled,
                interval = nagIntervalMinutes.toMinutesOr(defaults.alerts.nag.interval),
                rounds = nagRounds.takeIf { it > 0 } ?: defaults.alerts.nag.rounds,
                escalate = nagEscalate
            ),
            alarmSoundUri = alarmSoundUri,
            vibrate = vibrate,
            alarmTimeout = alarmTimeoutMinutes.toMinutesOr(defaults.alerts.alarmTimeout)
        ),
        theme = enumOr(theme, defaults.theme),
        dynamicColor = dynamicColor,
        lastCelebratedDay = lastCelebratedEpochDay?.let(LocalDate::ofEpochDay)
    )

    companion object {
        const val CURRENT_VERSION = 1

        fun from(settings: UserSettings) = SettingsDocument(
            onboardingCompleted = settings.onboardingCompleted,
            glassSizeMl = settings.glassSize.ml,
            quickAddSizesMl = settings.quickAddSizes.map { it.ml },
            unit = settings.unit.name,
            remindersEnabled = settings.schedule.enabled,
            intervalMinutes = settings.schedule.interval.toMinutes(),
            windowStart = settings.schedule.window.start.toString(),
            windowEnd = settings.schedule.window.end.toString(),
            days = settings.schedule.days.map { it.value }.sorted(),
            resetOnDrink = settings.schedule.resetOnDrink,
            pausedUntilUtc = (settings.pause as? PauseState.Until)?.until?.toEpochMilli(),
            pausedIndefinitely = settings.pause == PauseState.Indefinitely,
            scheduleChangedAtUtc = settings.scheduleChangedAt?.toEpochMilli(),
            alertStyle = settings.alerts.style.name,
            snoozeOptionsMinutes = settings.alerts.snoozeOptions.map { it.toMinutes() },
            defaultSnoozeMinutes = settings.alerts.defaultSnooze.toMinutes(),
            stickyRepost = settings.alerts.stickyRepost,
            rePeekIntervalMinutes = settings.alerts.rePeekInterval.toMinutes(),
            nagEnabled = settings.alerts.nag.enabled,
            nagIntervalMinutes = settings.alerts.nag.interval.toMinutes(),
            nagRounds = settings.alerts.nag.rounds,
            nagEscalate = settings.alerts.nag.escalate,
            alarmSoundUri = settings.alerts.alarmSoundUri,
            vibrate = settings.alerts.vibrate,
            alarmTimeoutMinutes = settings.alerts.alarmTimeout.toMinutes(),
            theme = settings.theme.name,
            dynamicColor = settings.dynamicColor,
            lastCelebratedEpochDay = settings.lastCelebratedDay?.toEpochDay()
        )
    }
}

private inline fun <reified E : Enum<E>> enumOr(name: String, fallback: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: fallback

private fun Int.toVolumeOr(fallback: Volume) = if (this > 0) Volume(this) else fallback

private fun Long.toMinutesOr(fallback: Duration) = if (this > 0) Duration.ofMinutes(this) else fallback

private fun String.toTimeOr(fallback: LocalTime) = runCatching { LocalTime.parse(this) }.getOrDefault(fallback)
