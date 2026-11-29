package com.vipuljha.brim.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val glassSize: Volume = Volume(250),
    val quickAddSizes: List<Volume> = listOf(Volume(150), Volume(250), Volume(330), Volume(500)),
    val unit: VolumeUnit = VolumeUnit.ML,
    val schedule: ReminderSchedule = ReminderSchedule(),
    val pause: PauseState = PauseState.None,
    /** Set whenever the interval, window, days, master switch or pause changes; restarts the countdown. */
    val scheduleChangedAt: Instant? = null,
    val alerts: AlertSettings = AlertSettings(),
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val lastCelebratedDay: LocalDate? = null
)

data class ReminderSchedule(
    val enabled: Boolean = true,
    val interval: Duration = Duration.ofMinutes(60),
    val window: ActiveWindow = ActiveWindow(LocalTime.of(8, 0), LocalTime.of(22, 0)),
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val resetOnDrink: Boolean = true
)

/** Local wall-clock hours, both ends inclusive. */
data class ActiveWindow(val start: LocalTime, val end: LocalTime) {
    val crossesMidnight: Boolean get() = end <= start
}

sealed interface PauseState {
    fun isActiveAt(instant: Instant): Boolean

    data object None : PauseState {
        override fun isActiveAt(instant: Instant) = false
    }

    data class Until(val until: Instant) : PauseState {
        override fun isActiveAt(instant: Instant) = instant < until
    }

    data object Indefinitely : PauseState {
        override fun isActiveAt(instant: Instant) = true
    }
}

data class AlertSettings(
    val style: AlertStyle = AlertStyle.HEADS_UP,
    val snoozeOptions: List<Duration> = listOf(5L, 10L, 15L, 30L).map(Duration::ofMinutes),
    val defaultSnooze: Duration = Duration.ofMinutes(10),
    val stickyRepost: Boolean = false,
    val rePeekInterval: Duration = Duration.ofMinutes(15),
    val nag: NagSettings = NagSettings(),
    /** Null means the system's default alarm sound. */
    val alarmSoundUri: String? = null,
    val vibrate: Boolean = true,
    val alarmTimeout: Duration = Duration.ofMinutes(2)
)

data class NagSettings(
    val enabled: Boolean = false,
    val interval: Duration = Duration.ofMinutes(15),
    val rounds: Int = 2,
    val escalate: Boolean = false
)

/** The three quick-add buttons: the user's picks except the usual glass, topped up from defaults. */
val UserSettings.quickAmountsMl: List<Int>
    get() {
        val glass = glassSize.ml
        val picks = quickAddSizes.map { it.ml }.filter { it != glass }.distinct()
        val fill = QUICK_DEFAULTS_ML.filter { it != glass && it !in picks }
        return (picks + fill).take(QUICK_COUNT).sorted()
    }

private const val QUICK_COUNT = 3
private val QUICK_DEFAULTS_ML = listOf(150, 250, 330, 500, 200, 400, 100, 750)
