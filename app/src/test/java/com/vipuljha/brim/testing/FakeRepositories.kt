package com.vipuljha.brim.testing

import com.vipuljha.brim.domain.CurrentDay
import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.TransactionRunner
import com.vipuljha.brim.domain.stats.GoalTimeline
import com.vipuljha.brim.model.DailyTotal
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.HourlyTotal
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.OutcomeBreakdown
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.ReminderStats
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.sum
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private fun DateRange?.includes(date: LocalDate) = this == null || date in this

class FakeGoalRepository(vararg initial: GoalChange) : GoalRepository {
    val changes = MutableStateFlow(initial.sortedBy { it.effectiveFrom })
    private var nextId = 1L

    override fun observeChanges(): Flow<List<GoalChange>> = changes

    override fun observeGoalFor(day: LocalDate): Flow<Volume> = changes.map { GoalTimeline(it).goalFor(day) }

    override suspend fun goalFor(day: LocalDate): Volume = GoalTimeline(changes.value).goalFor(day)

    override suspend fun changeOn(day: LocalDate): GoalChange? = changes.value.find { it.effectiveFrom == day }

    override suspend fun latestBefore(day: LocalDate): GoalChange? = changes.value.lastOrNull { it.effectiveFrom < day }

    override suspend fun save(change: GoalChange) {
        val stored = change.copy(id = nextId++)
        changes.update { list ->
            (list.filterNot { it.effectiveFrom == change.effectiveFrom } + stored).sortedBy { it.effectiveFrom }
        }
    }

    override suspend fun deleteOn(day: LocalDate) {
        changes.update { list -> list.filterNot { it.effectiveFrom == day } }
    }
}

class FakeIntakeRepository(private val goals: FakeGoalRepository = FakeGoalRepository()) : IntakeRepository {
    val entries = MutableStateFlow<List<IntakeEntry>>(emptyList())
    private var nextId = 1L

    override fun observeEntries(range: DateRange): Flow<List<IntakeEntry>> =
        entries.map { list -> list.filter { it.localDate in range }.sortedBy { it.timestamp } }

    override fun observeAllEntries(): Flow<List<IntakeEntry>> = entries.map { list ->
        list.sortedByDescending { it.timestamp }
    }

    override fun observeTotal(day: LocalDate): Flow<Volume> =
        entries.map { list -> list.filter { it.localDate == day }.map { it.amount }.sum() }

    override fun observeDailyProgress(range: DateRange?): Flow<List<DayProgress>> =
        combine(observeDailyTotals(), goals.changes) { totals, changes ->
            val timeline = GoalTimeline(changes)
            totals.filter { range.includes(it.date) }.map { DayProgress(it.date, it.total, timeline.goalFor(it.date)) }
        }

    override fun observeDailyTotals(): Flow<List<DailyTotal>> = entries.map { list ->
        list.groupBy {
            it.localDate
        }.toSortedMap().map { (date, dayEntries) -> DailyTotal(date, dayEntries.map { it.amount }.sum()) }
    }

    override fun observeHourlyTotals(range: DateRange?): Flow<List<HourlyTotal>> = entries.map { list ->
        list.filter { range.includes(it.localDate) }
            .groupBy { it.localMinuteOfDay / 60 }
            .toSortedMap()
            .map { (hour, hourEntries) -> HourlyTotal(hour, hourEntries.map { it.amount }.sum(), hourEntries.size) }
    }

    override suspend fun get(id: Long): IntakeEntry? = entries.value.find { it.id == id }

    override suspend fun latest(): IntakeEntry? = entries.value.maxByOrNull { it.timestamp }

    override suspend fun add(entry: IntakeEntry): Long {
        val id = if (entry.id != 0L) entry.id else nextId++
        nextId = maxOf(nextId, id + 1)
        entries.update { it + entry.copy(id = id) }
        return id
    }

    override suspend fun update(entry: IntakeEntry) {
        entries.update { list -> list.map { if (it.id == entry.id) entry else it } }
    }

    override suspend fun delete(id: Long) {
        entries.update { list -> list.filterNot { it.id == id } }
    }
}

class FakeReminderEventRepository : ReminderEventRepository {
    val events = MutableStateFlow<List<ReminderEvent>>(emptyList())
    private var nextId = 1L

    override fun observeEvents(range: DateRange): Flow<List<ReminderEvent>> =
        events.map { list -> list.filter { it.localDate in range }.sortedBy { it.firedAt } }

    override fun observeAllEvents(): Flow<List<ReminderEvent>> = events.map { list ->
        list.sortedByDescending { it.firedAt }
    }

    override fun observeStats(range: DateRange?): Flow<ReminderStats> = events.map { list ->
        val inRange = list.filter { range.includes(it.localDate) }
        val counts = inRange.groupingBy { it.outcome }.eachCount()
        val responses = inRange.mapNotNull { event ->
            event.respondedAt?.let { Duration.between(event.firedAt, it).toMillis() }
        }
        ReminderStats(
            outcomes = OutcomeBreakdown(
                drank = counts[ReminderOutcome.DRANK] ?: 0,
                snoozed = counts[ReminderOutcome.SNOOZED] ?: 0,
                skipped = counts[ReminderOutcome.SKIPPED] ?: 0,
                missed = counts[ReminderOutcome.MISSED] ?: 0,
                pending = counts[ReminderOutcome.PENDING] ?: 0
            ),
            averageResponseTime = responses.takeIf {
                it.isNotEmpty()
            }?.let { Duration.ofMillis(it.average().toLong()) },
            averageSnoozesPerReminder = inRange.takeIf { it.isNotEmpty() }?.map { it.snoozeCount }?.average()
        )
    }

    override suspend fun get(id: Long): ReminderEvent? = events.value.find { it.id == id }

    override suspend fun latest(): ReminderEvent? = events.value.maxByOrNull { it.firedAt }

    override suspend fun openEvent(): ReminderEvent? = events.value.filter { it.isOpen }.maxByOrNull { it.firedAt }

    override suspend fun add(event: ReminderEvent): Long {
        val id = if (event.id != 0L) event.id else nextId++
        nextId = maxOf(nextId, id + 1)
        events.update { it + event.copy(id = id) }
        return id
    }

    override suspend fun update(event: ReminderEvent) {
        events.update { list -> list.map { if (it.id == event.id) event else it } }
    }
}

class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {
    val current = MutableStateFlow(initial)

    override val settings: Flow<UserSettings> = current

    override suspend fun update(transform: (UserSettings) -> UserSettings): UserSettings {
        current.update(transform)
        return current.value
    }
}

class FakeReminderScheduler : ReminderScheduler {
    var rescheduleCount = 0
        private set

    override suspend fun reschedule() {
        rescheduleCount++
    }
}

class ImmediateTransactionRunner : TransactionRunner {
    var transactions = 0
        private set

    override suspend fun <R> inTransaction(block: suspend () -> R): R {
        transactions++
        return block()
    }
}

/** Today according to [clock]; call [refresh] after moving the clock to emit a new day. */
class FakeCurrentDay(private val clock: Clock) : CurrentDay {
    private val ticks = MutableStateFlow(0)

    override fun today(): LocalDate = LocalDate.now(clock)

    override fun changes(): Flow<LocalDate> = ticks.map { today() }.distinctUntilChanged()

    fun refresh() {
        ticks.update { it + 1 }
    }
}
