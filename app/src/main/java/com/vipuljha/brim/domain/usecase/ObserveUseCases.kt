package com.vipuljha.brim.domain.usecase

import com.vipuljha.brim.di.DefaultDispatcher
import com.vipuljha.brim.domain.CurrentDay
import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.stats.GoalTimeline
import com.vipuljha.brim.domain.stats.StatsCalculator
import com.vipuljha.brim.model.DashboardStats
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.DaySummary
import com.vipuljha.brim.model.sum
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn

/** Today's drinks, reminders, total and goal; moves on to the new day at midnight. */
class ObserveToday @Inject constructor(
    private val intake: IntakeRepository,
    private val events: ReminderEventRepository,
    private val goals: GoalRepository,
    private val currentDay: CurrentDay,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<DaySummary> = currentDay.changes().flatMapLatest { day ->
        val range = DateRange(day, day)
        val drinks = intake.observeEntries(range)
        combine(drinks, events.observeEvents(range), goals.observeGoalFor(day)) { entries, dayEvents, goal ->
            DaySummary(day, DayProgress(day, entries.map { it.amount }.sum(), goal), entries, dayEvents)
        }
    }.flowOn(dispatcher)
}

/** Every day with drinks or reminders, newest day first; entries and events inside a day oldest first. */
class ObserveHistory @Inject constructor(
    private val intake: IntakeRepository,
    private val events: ReminderEventRepository,
    private val goals: GoalRepository,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher
) {
    // Grouping months of entries is real work; it stays off the main thread.
    operator fun invoke(): Flow<List<DaySummary>> =
        combine(intake.observeAllEntries(), events.observeAllEvents(), goals.observeChanges()) {
                entries,
                all,
                changes
            ->
            val timeline = GoalTimeline(changes)
            val entriesByDay = entries.groupBy { it.localDate }
            val eventsByDay = all.groupBy { it.localDate }
            (entriesByDay.keys + eventsByDay.keys).sortedDescending().map { day ->
                val dayEntries = entriesByDay[day].orEmpty().sortedBy { it.timestamp }
                DaySummary(
                    date = day,
                    progress = DayProgress(day, dayEntries.map { it.amount }.sum(), timeline.goalFor(day)),
                    entries = dayEntries,
                    events = eventsByDay[day].orEmpty().sortedBy { it.firedAt }
                )
            }
        }.flowOn(dispatcher)
}

/** Dashboard numbers for [range], or for all time since first use when it's null. */
class ObserveDashboard @Inject constructor(
    private val intake: IntakeRepository,
    private val events: ReminderEventRepository,
    private val goals: GoalRepository,
    private val currentDay: CurrentDay,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(range: DateRange?): Flow<DashboardStats> = currentDay.changes().flatMapLatest { today ->
        combine(
            intake.observeDailyTotals(),
            goals.observeChanges(),
            intake.observeHourlyTotals(range),
            events.observeStats(range)
        ) { totals, changes, hourly, reminders ->
            val calculator = StatsCalculator(totals, changes, today)
            val shown = range ?: DateRange(calculator.firstDay ?: today, today)
            DashboardStats(
                today = today,
                period = calculator.period(shown),
                streaks = calculator.streaks(),
                hours = StatsCalculator.hourDistribution(hourly),
                reminders = reminders,
                heatmap = calculator.heatmap(shown),
                allTime = calculator.allTime()
            )
        }
    }.flowOn(dispatcher)
}
