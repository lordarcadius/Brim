package com.vipuljha.brim.feature.home

import androidx.compose.runtime.Immutable
import com.vipuljha.brim.ui.TimelineItem
import com.vipuljha.brim.ui.format.Greeting
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** What can make reminders unreliable, in the order Home shows them (DESIGN.md §7). */
enum class ReliabilityIssue { NotificationsOff, ChannelOff, ExactAlarmsOff, BatteryRestricted }

@Immutable
sealed interface PauseEnd {
    @Immutable
    data class At(val time: LocalTime) : PauseEnd

    data object Tomorrow : PauseEnd

    /** Two or more days away, e.g. over days without reminders. */
    @Immutable
    data class OnDay(val day: DayOfWeek) : PauseEnd

    data object Indefinite : PauseEnd
}

@Immutable
sealed interface HomeBanner {
    data object None : HomeBanner

    @Immutable
    data class Paused(val until: PauseEnd) : HomeBanner

    @Immutable
    data class Attention(val issue: ReliabilityIssue) : HomeBanner
}

@Immutable
sealed interface NextReminder {
    @Immutable
    data class At(val time: LocalTime, val minutesUntil: Int, val mayBeLate: Boolean = false) : NextReminder

    @Immutable
    data class Tomorrow(val time: LocalTime) : NextReminder

    /** Two or more days away, e.g. over days without reminders. */
    @Immutable
    data class OnDay(val time: LocalTime, val day: DayOfWeek) : NextReminder

    @Immutable
    data class Paused(val until: PauseEnd) : NextReminder

    data object Off : NextReminder
}

@Immutable
data class HomeUiState(
    val date: LocalDate,
    val greeting: Greeting,
    val intakeMl: Int,
    val goalMl: Int,
    val ounces: Boolean = false,
    val glassMl: Int = 250,
    val quickAmountsMl: ImmutableList<Int> = persistentListOf(150, 330, 500),
    val banner: HomeBanner = HomeBanner.None,
    val next: NextReminder,
    val streakDays: Int,
    val streakDots: Int,
    val today: ImmutableList<TimelineItem> = persistentListOf(),
    /** Set right after a log or delete, while Undo is offered. */
    val undoMl: Int? = null,
    /** Bumped on every log, so the water splashes once per log. */
    val splashKey: Int = 0,
    /** Bumped once, the first time the goal is reached today. */
    val celebrateKey: Int = 0,
    val initialLevel: Float? = null
) {
    val goalReached: Boolean get() = intakeMl >= goalMl
    val level: Float get() = if (goalMl <= 0) 0f else (intakeMl.toFloat() / goalMl).coerceIn(0f, 1f)
    val percent: Int get() = if (goalMl <= 0) 0 else (intakeMl * 100 / goalMl)
}

sealed interface HomeIntent {
    data class Log(val ml: Int) : HomeIntent

    data object OpenAddDrink : HomeIntent

    data object Undo : HomeIntent

    data object DismissUndo : HomeIntent

    data object Resume : HomeIntent

    data class Fix(val issue: ReliabilityIssue) : HomeIntent

    data object OpenPause : HomeIntent

    data object OpenReminders : HomeIntent

    data object OpenHistory : HomeIntent
}
