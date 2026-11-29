package com.vipuljha.brim.feature.dashboard

import androidx.lifecycle.viewModelScope
import com.vipuljha.brim.domain.CurrentDay
import com.vipuljha.brim.domain.usecase.ObserveDashboard
import com.vipuljha.brim.domain.usecase.ObserveSettings
import com.vipuljha.brim.model.DashboardStats
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.GoalPeriod as ModelGoalPeriod
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Which period is on screen: a range and how many weeks or months back from the current one. */
private data class Selection(val range: DashboardRange = DashboardRange.Week, val back: Int = 0, val bar: Int? = null)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val observeDashboard: ObserveDashboard,
    observeSettings: ObserveSettings,
    currentDay: CurrentDay
) : MviViewModel<DashboardUiState?, DashboardIntent, Nothing>() {
    private val selection = MutableStateFlow(Selection())

    override val state: StateFlow<DashboardUiState?> = combine(selection, currentDay.changes()) { selection, today ->
        selection to
            today
    }
        .flatMapLatest { (selection, today) ->
            observeDashboard(rangeFor(selection, today)).map { stats -> Triple(selection, today, stats) }
        }
        .combine(observeSettings()) { (selection, today, stats), settings ->
            toState(selection, today, stats, settings.unit == VolumeUnit.FL_OZ)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    override fun onIntent(intent: DashboardIntent) {
        when (intent) {
            is DashboardIntent.SelectRange -> selection.value = Selection(range = intent.range)
            DashboardIntent.Previous -> selection.update { it.copy(back = it.back + 1, bar = null) }
            DashboardIntent.Next -> selection.update { it.copy(back = (it.back - 1).coerceAtLeast(0), bar = null) }
            is DashboardIntent.SelectBar -> selection.update { it.copy(bar = intent.index) }
        }
    }

    private fun rangeFor(selection: Selection, today: LocalDate): DateRange? = when (selection.range) {
        DashboardRange.Week -> DateRange.weekOf(today.minusWeeks(selection.back.toLong()))
        DashboardRange.Month -> DateRange.monthOf(YearMonth.from(today).minusMonths(selection.back.toLong()))
        DashboardRange.AllTime -> null
    }

    private fun toState(
        selection: Selection,
        today: LocalDate,
        stats: DashboardStats,
        ounces: Boolean
    ): DashboardUiState {
        val goal = stats.period.days.lastOrNull()?.goal?.ml ?: stats.allTime.goalHistory.firstOrNull()?.goal?.ml ?: 2000
        val firstDay = stats.allTime.firstDay
        val base =
            DashboardUiState(range = selection.range, goalMl = goal, ounces = ounces, selectedBar = selection.bar)
        return when (selection.range) {
            DashboardRange.Week -> base.copy(week = week(stats, today, firstDay))
            DashboardRange.Month -> base.copy(month = month(stats, today, firstDay))
            DashboardRange.AllTime -> base.copy(allTime = allTime(stats))
        }
    }

    private fun week(stats: DashboardStats, today: LocalDate, firstDay: LocalDate?): WeekStats {
        val range = stats.period.range
        val byDate = stats.period.days.associateBy { it.date }
        val days = range.days().map { date ->
            val progress = byDate[date]
            val noData = date.isAfter(today) || firstDay == null || date.isBefore(firstDay)
            DayTotal(date, if (noData) null else progress?.total?.ml ?: 0, progress?.goal?.ml ?: 2000)
        }
        val hours = (7..22).map { hour -> stats.hours.hours.firstOrNull { it.hour == hour }?.count?.toFloat() ?: 0f }
        val outcomes = stats.reminders.outcomes
        return WeekStats(
            start = range.start,
            isCurrent = !range.endInclusive.isBefore(today),
            today = today,
            canGoBack = firstDay != null && range.start.isAfter(firstDay),
            days = days.toImmutableList(),
            averageMl = stats.period.averageDaily?.ml?.takeIf { stats.allTime.daysTracked >= 3 },
            goalHitDays = stats.period.goalHitDays,
            daysCounted = stats.period.countedDays,
            currentStreak = stats.streaks.current,
            bestStreak = stats.streaks.best,
            responseMinutes = stats.reminders.averageResponseTime?.toMinutes()?.toInt(),
            snoozesPerReminder = stats.reminders.averageSnoozesPerReminder?.toFloat(),
            outcomes = OutcomeCounts(outcomes.drank, outcomes.snoozed, outcomes.missed + outcomes.skipped),
            hourly = hours.toImmutableList(),
            peakHours = stats.hours.peakHours.take(2).toImmutableList(),
            firstDays = stats.allTime.daysTracked < 3
        )
    }

    private fun month(stats: DashboardStats, today: LocalDate, firstDay: LocalDate?): MonthStats {
        val range = stats.period.range
        val heat = stats.heatmap.associateBy { it.date }
        val days = range.days().map { date ->
            val day = heat[date]
            val noData = day == null || day.isFuture || day.isBeforeFirstUse
            DayTotal(date, if (noData) null else day.total.ml, day?.goal?.ml ?: 2000)
        }
        return MonthStats(
            month = YearMonth.from(range.start),
            isCurrent = !range.endInclusive.isBefore(today),
            canGoBack = firstDay != null && range.start.isAfter(firstDay),
            today = today,
            days = days.toImmutableList(),
            goalHitDays = stats.period.goalHitDays,
            daysSoFar = stats.period.countedDays,
            averageMl = stats.period.averageDaily?.ml,
            totalMl = stats.period.total.ml,
            bestDayMl = stats.period.bestDay?.total?.ml,
            bestDay = stats.period.bestDay?.date,
            answeredPercent = stats.reminders.outcomes.answeredRate?.let { (it * 100).roundToInt() }
        )
    }

    private fun allTime(stats: DashboardStats): AllTimeStats? {
        val all = stats.allTime
        val since = all.firstDay ?: return null
        return AllTimeStats(
            since = since,
            totalMl = all.total.ml,
            daysTracked = all.daysTracked,
            months = all.monthlyAverages.map { it.month to it.averageDaily.ml }.toImmutableList(),
            goalHitDays = stats.period.goalHitDays,
            bestStreak = stats.streaks.best,
            bestStreakFrom = null,
            bestStreakTo = null,
            bestDayMl = stats.period.bestDay?.total?.ml,
            bestDay = stats.period.bestDay?.date,
            responseMinutes = stats.reminders.averageResponseTime?.toMinutes()?.toInt(),
            answeredPercent = stats.reminders.outcomes.answeredRate?.let { (it * 100).roundToInt() },
            goals = all.goalHistory.sortedByDescending { it.from }.map(ModelGoalPeriod::toUi).toImmutableList()
        )
    }
}

private fun ModelGoalPeriod.toUi() = GoalPeriod(goal.ml, from, to)
