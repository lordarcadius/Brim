package com.vipuljha.brim.domain.stats

import com.vipuljha.brim.model.AllTimeStats
import com.vipuljha.brim.model.DailyTotal
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.GoalPeriod
import com.vipuljha.brim.model.HeatLevel
import com.vipuljha.brim.model.HeatmapDay
import com.vipuljha.brim.model.HourDistribution
import com.vipuljha.brim.model.HourlyTotal
import com.vipuljha.brim.model.MonthlyAverage
import com.vipuljha.brim.model.PeriodStats
import com.vipuljha.brim.model.Streaks
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.sum
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/**
 * Dashboard numbers from per-day totals (summed in SQL) and the goal history.
 *
 * - Each day is judged against the goal in effect that day.
 * - Use starts on the first day with a drink or a goal; days after that without drinks count as 0 ml.
 * - Counted days run from first use to yesterday, plus today once its goal is met.
 */
class StatsCalculator(totals: List<DailyTotal>, goals: List<GoalChange>, private val today: LocalDate) {
    private val totalsByDay = totals.associate { it.date to it.total }
    private val goalChanges = goals.sortedBy { it.effectiveFrom }
    private val timeline = GoalTimeline(goalChanges)

    val firstDay: LocalDate? = listOfNotNull(totals.minOfOrNull { it.date }, goalChanges.firstOrNull()?.effectiveFrom)
        .minOrNull()
        ?.let { minOf(it, today) }

    fun dailyProgress(range: DateRange): List<DayProgress> = range.days().map(::progressOn)

    fun period(range: DateRange): PeriodStats {
        val days = dailyProgress(range)
        val counted = days.filter(::isCounted)
        val hits = counted.count { it.met }
        return PeriodStats(
            range = range,
            days = days,
            total = days.map { it.total }.sum(),
            countedDays = counted.size,
            goalHitDays = hits,
            averageDaily = counted.averageTotal(),
            goalHitRate = if (counted.isEmpty()) null else hits.toDouble() / counted.size,
            bestDay = days.filter { it.total > Volume.ZERO }.maxByOrNull { it.total }
        )
    }

    fun streaks(): Streaks {
        val metDays = totalsByDay.keys.filter { progressOn(it).met }.toSortedSet()
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in metDays) {
            run = if (previous != null && day == previous.plusDays(1)) run + 1 else 1
            best = maxOf(best, run)
            previous = day
        }
        var current = 0
        var day = if (today in metDays) today else today.minusDays(1)
        while (day in metDays) {
            current++
            day = day.minusDays(1)
        }
        return Streaks(current, best)
    }

    fun heatmap(range: DateRange): List<HeatmapDay> = range.days().map { date ->
        val progress = progressOn(date)
        val isFuture = date > today
        val isBeforeFirstUse = firstDay == null || date < firstDay
        val level = when {
            isFuture || isBeforeFirstUse || progress.total == Volume.ZERO -> HeatLevel.NONE
            progress.met -> HeatLevel.GOAL_MET
            progress.fraction < 1f / 3 -> HeatLevel.LOW
            progress.fraction < 2f / 3 -> HeatLevel.MEDIUM
            else -> HeatLevel.HIGH
        }
        HeatmapDay(date, progress.total, progress.goal, level, isFuture, isBeforeFirstUse)
    }

    /** Average per counted day for every month since first use, against that month's average goal. */
    fun monthlyAverages(): List<MonthlyAverage> {
        val first = firstDay ?: return emptyList()
        val last = YearMonth.from(today)
        return generateSequence(YearMonth.from(first)) { it.plusMonths(1) }
            .takeWhile { it <= last }
            .mapNotNull { month ->
                val counted = dailyProgress(DateRange.monthOf(month)).filter(::isCounted)
                val average = counted.averageTotal() ?: return@mapNotNull null
                MonthlyAverage(month, average, Volume(counted.map { it.goal.ml }.average().roundToInt()))
            }
            .toList()
    }

    /** Newest first. */
    fun goalHistory(): List<GoalPeriod> = goalChanges.mapIndexed { index, change ->
        GoalPeriod(change.goal, change.effectiveFrom, goalChanges.getOrNull(index + 1)?.effectiveFrom?.minusDays(1))
    }.reversed()

    fun allTime() = AllTimeStats(
        firstDay = firstDay,
        daysTracked = firstDay?.let { DateRange(it, today).length } ?: 0,
        total = totalsByDay.values.sum(),
        monthlyAverages = monthlyAverages(),
        goalHistory = goalHistory()
    )

    private fun progressOn(day: LocalDate) = DayProgress(day, totalsByDay[day] ?: Volume.ZERO, timeline.goalFor(day))

    private fun isCounted(progress: DayProgress): Boolean {
        val first = firstDay ?: return false
        return progress.date >= first && (progress.date < today || (progress.date == today && progress.met))
    }

    private fun List<DayProgress>.averageTotal(): Volume? =
        if (isEmpty()) null else Volume(map { it.total.ml }.average().roundToInt())

    companion object {
        /** Ranks hours by how often you drink, then by how much. */
        fun hourDistribution(hourly: List<HourlyTotal>): HourDistribution {
            val byHour = hourly.associateBy { it.hour }
            val hours = (0..23).map { byHour[it] ?: HourlyTotal(it, Volume.ZERO, 0) }
            val ranked = hours.filter { it.count > 0 }
                .sortedWith(
                    compareByDescending<HourlyTotal> {
                        it.count
                    }.thenByDescending { it.total }.thenBy { it.hour }
                )
            val first = ranked.firstOrNull() ?: return HourDistribution(hours, emptyList())
            val second = ranked.firstOrNull { (it.hour - first.hour).mod(24) !in setOf(0, 1, 23) }
            return HourDistribution(hours, listOfNotNull(first.hour, second?.hour).sorted())
        }
    }
}
