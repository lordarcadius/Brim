package com.vipuljha.brim.model

import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth

data class DailyTotal(val date: LocalDate, val total: Volume)

data class DayProgress(val date: LocalDate, val total: Volume, val goal: Volume) {
    val met: Boolean get() = total >= goal
    val fraction: Float get() = if (goal.ml <= 0) 0f else total.ml.toFloat() / goal.ml
}

data class HourlyTotal(val hour: Int, val total: Volume, val count: Int)

data class HourDistribution(
    /** All 24 hours, zero-filled. */
    val hours: List<HourlyTotal>,
    /** Up to two busiest hours that aren't next to each other, earliest first. */
    val peakHours: List<Int>
)

data class OutcomeBreakdown(
    val drank: Int = 0,
    val snoozed: Int = 0,
    val skipped: Int = 0,
    val missed: Int = 0,
    val pending: Int = 0
) {
    val total: Int get() = drank + snoozed + skipped + missed + pending
    val resolved: Int get() = total - pending

    /** Share of resolved reminders that were drunk or snoozed; null before any resolved. */
    val answeredRate: Double? get() = if (resolved == 0) null else (drank + snoozed).toDouble() / resolved

    fun countOf(outcome: ReminderOutcome) = when (outcome) {
        ReminderOutcome.PENDING -> pending
        ReminderOutcome.SNOOZED -> snoozed
        ReminderOutcome.DRANK -> drank
        ReminderOutcome.SKIPPED -> skipped
        ReminderOutcome.MISSED -> missed
    }
}

/** Reminder numbers aggregated in SQL for a range of days. */
data class ReminderStats(
    val outcomes: OutcomeBreakdown,
    val averageResponseTime: Duration?,
    val averageSnoozesPerReminder: Double?
) {
    companion object {
        val EMPTY = ReminderStats(OutcomeBreakdown(), null, null)
    }
}

data class Streaks(val current: Int, val best: Int)

/**
 * Intake numbers for a range. "Counted" days run from the first day of use to yesterday, plus
 * today once its goal is met, so the day in progress never drags averages down.
 */
data class PeriodStats(
    val range: DateRange,
    /** Every day of the range, zero-filled, each with the goal in effect that day. */
    val days: List<DayProgress>,
    val total: Volume,
    val countedDays: Int,
    val goalHitDays: Int,
    val averageDaily: Volume?,
    val goalHitRate: Double?,
    val bestDay: DayProgress?
)

enum class HeatLevel { NONE, LOW, MEDIUM, HIGH, GOAL_MET }

data class HeatmapDay(
    val date: LocalDate,
    val total: Volume,
    val goal: Volume,
    val level: HeatLevel,
    val isFuture: Boolean,
    val isBeforeFirstUse: Boolean
)

data class MonthlyAverage(val month: YearMonth, val averageDaily: Volume, val goal: Volume) {
    val metGoal: Boolean get() = averageDaily >= goal
}

/** A goal and the days it applied to; [to] is null for the goal in effect now. */
data class GoalPeriod(val goal: Volume, val from: LocalDate, val to: LocalDate?)

data class AllTimeStats(
    val firstDay: LocalDate?,
    /** Calendar days from the first day of use to today, inclusive. */
    val daysTracked: Int,
    val total: Volume,
    val monthlyAverages: List<MonthlyAverage>,
    val goalHistory: List<GoalPeriod>
)

/** Everything a dashboard range shows. Reminder and hour numbers cover the same range as [period]. */
data class DashboardStats(
    val today: LocalDate,
    val period: PeriodStats,
    val streaks: Streaks,
    val hours: HourDistribution,
    val reminders: ReminderStats,
    val heatmap: List<HeatmapDay>,
    val allTime: AllTimeStats
)
