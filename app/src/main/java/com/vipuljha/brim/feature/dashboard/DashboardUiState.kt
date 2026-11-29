package com.vipuljha.brim.feature.dashboard

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

enum class DashboardRange { Week, Month, AllTime }

/** One day's total; [totalMl] null means no data (before first use, or in the future). */
@Immutable
data class DayTotal(val date: LocalDate, val totalMl: Int?, val goalMl: Int)

@Immutable
data class OutcomeCounts(val drank: Int, val snoozed: Int, val missed: Int) {
    val total: Int get() = drank + snoozed + missed
}

@Immutable
data class WeekStats(
    val start: LocalDate,
    val isCurrent: Boolean,
    val today: LocalDate,
    val canGoBack: Boolean,
    val days: ImmutableList<DayTotal>,
    val averageMl: Int?,
    val goalHitDays: Int,
    val daysCounted: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val responseMinutes: Int?,
    val snoozesPerReminder: Float?,
    val outcomes: OutcomeCounts,
    /** Share of drinks per hour from 07 to 22. */
    val hourly: ImmutableList<Float>,
    val peakHours: ImmutableList<Int>,
    /** True in the first days, before averages mean anything. */
    val firstDays: Boolean = false
)

@Immutable
data class MonthStats(
    val month: YearMonth,
    val isCurrent: Boolean,
    val canGoBack: Boolean,
    val today: LocalDate,
    val days: ImmutableList<DayTotal>,
    val goalHitDays: Int,
    val daysSoFar: Int,
    val averageMl: Int?,
    val totalMl: Int,
    val bestDayMl: Int?,
    val bestDay: LocalDate?,
    val answeredPercent: Int?
)

@Immutable
data class GoalPeriod(val goalMl: Int, val from: LocalDate, val to: LocalDate?)

@Immutable
data class AllTimeStats(
    val since: LocalDate,
    val totalMl: Int,
    val daysTracked: Int,
    val months: ImmutableList<Pair<YearMonth, Int>>,
    val goalHitDays: Int,
    val bestStreak: Int,
    val bestStreakFrom: LocalDate?,
    val bestStreakTo: LocalDate?,
    val bestDayMl: Int?,
    val bestDay: LocalDate?,
    val responseMinutes: Int?,
    val answeredPercent: Int?,
    val goals: ImmutableList<GoalPeriod>
)

@Immutable
data class DashboardUiState(
    val range: DashboardRange,
    val goalMl: Int,
    val ounces: Boolean = false,
    val week: WeekStats? = null,
    val month: MonthStats? = null,
    val allTime: AllTimeStats? = null,
    val selectedBar: Int? = null
)

sealed interface DashboardIntent {
    data class SelectRange(val range: DashboardRange) : DashboardIntent

    data object Previous : DashboardIntent

    data object Next : DashboardIntent

    data class SelectBar(val index: Int) : DashboardIntent
}

object DashboardSamples {
    private val today = LocalDate.of(2026, 11, 29)
    private val monday = LocalDate.of(2026, 11, 23)

    private val hourly =
        listOf(0.2f, 0.5f, 0.7f, 1f, 0.6f, 0.45f, 0.5f, 0.75f, 0.95f, 0.6f, 0.4f, 0.45f, 0.5f, 0.35f, 0.2f, 0.1f)

    val week = DashboardUiState(
        range = DashboardRange.Week,
        goalMl = 2000,
        selectedBar = 2,
        week = WeekStats(
            start = monday,
            isCurrent = true,
            today = today,
            canGoBack = true,
            days = listOf(2100, 2050, 2300, 1900, 2150, 2020, null).mapIndexed { i, v ->
                DayTotal(monday.plusDays(i.toLong()), v, 2000)
            }
                .toImmutableList(),
            averageMl = 2010,
            goalHitDays = 6,
            daysCounted = 6,
            currentStreak = 6,
            bestStreak = 14,
            responseMinutes = 3,
            snoozesPerReminder = 0.2f,
            outcomes = OutcomeCounts(71, 17, 10),
            hourly = hourly.toImmutableList(),
            peakHours = persistentListOf(10, 15)
        )
    )

    val firstDays = DashboardUiState(
        range = DashboardRange.Week,
        goalMl = 2000,
        week = WeekStats(
            start = monday,
            isCurrent = true,
            today = today,
            canGoBack = false,
            days = listOf(null, null, null, null, null, 1750, 750).mapIndexed { i, v ->
                DayTotal(monday.plusDays(i.toLong()), v, 2000)
            }
                .toImmutableList(),
            averageMl = null,
            goalHitDays = 0,
            daysCounted = 2,
            currentStreak = 0,
            bestStreak = 0,
            responseMinutes = null,
            snoozesPerReminder = null,
            outcomes = OutcomeCounts(3, 1, 0),
            hourly = hourly.toImmutableList(),
            peakHours = persistentListOf(10, 15),
            firstDays = true
        )
    )

    val month = DashboardUiState(
        range = DashboardRange.Month,
        goalMl = 2000,
        month = run {
            val met = setOf(1, 2, 3, 5, 6, 9, 10, 12, 13, 16, 17, 19, 20, 23, 24, 25, 26, 27, 28)
            val partial = mapOf(
                4 to 1700, 7 to 1300, 8 to 1750, 11 to 900, 14 to 1350, 15 to 1800, 18 to 1700,
                21 to 1250, 22 to 1650, 29 to 1250
            )
            MonthStats(
                month = YearMonth.of(2026, 11),
                isCurrent = true,
                canGoBack = true,
                today = today,
                days = (1..30).map { d ->
                    val date = LocalDate.of(2026, 11, d)
                    DayTotal(
                        date,
                        if (d == 30) {
                            null
                        } else if (d in met) {
                            2200
                        } else {
                            partial[d]
                        },
                        2000
                    )
                }.toImmutableList(),
                goalHitDays = 19,
                daysSoFar = 28,
                averageMl = 1860,
                totalMl = 53_900,
                bestDayMl = 2650,
                bestDay = LocalDate.of(2026, 11, 17),
                answeredPercent = 88
            )
        }
    )

    val allTime = DashboardUiState(
        range = DashboardRange.AllTime,
        goalMl = 2000,
        selectedBar = 3,
        allTime = AllTimeStats(
            since = LocalDate.of(2026, 6, 12),
            totalMl = 309_000,
            daysTracked = 171,
            months = listOf(6 to 1540, 7 to 1720, 8 to 1810, 9 to 2040, 10 to 1980, 11 to 1860).map { (m, v) ->
                YearMonth.of(2026, m) to
                    v
            }
                .toImmutableList(),
            goalHitDays = 99,
            bestStreak = 14,
            bestStreakFrom = LocalDate.of(2026, 11, 1),
            bestStreakTo = LocalDate.of(2026, 11, 14),
            bestDayMl = 3100,
            bestDay = LocalDate.of(2026, 9, 12),
            responseMinutes = 4,
            answeredPercent = 86,
            goals = persistentListOf(
                GoalPeriod(2000, LocalDate.of(2026, 9, 3), null),
                GoalPeriod(1800, LocalDate.of(2026, 6, 12), LocalDate.of(2026, 9, 2))
            )
        )
    )
}
