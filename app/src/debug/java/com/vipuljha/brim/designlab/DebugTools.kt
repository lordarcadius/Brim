package com.vipuljha.brim.designlab

import android.content.Context
import androidx.core.content.edit
import com.vipuljha.brim.data.ClockShift
import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.TransactionRunner
import com.vipuljha.brim.domain.usecase.UpdateSettings
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.reminders.ReminderCoordinator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

/** The app clock's offset, kept in the debug-only `debug_settings` store so alarms see it in any process. */
@Singleton
class DebugClockShift @Inject constructor(@param:ApplicationContext context: Context) : ClockShift {
    private val prefs = context.getSharedPreferences("debug_settings", Context.MODE_PRIVATE)
    private val current = MutableStateFlow(Duration.ofMinutes(prefs.getLong(KEY, 0)))
    val offset: StateFlow<Duration> = current.asStateFlow()

    override fun offset(): Duration = current.value

    fun set(offset: Duration) {
        prefs.edit { putLong(KEY, offset.toMinutes()) }
        current.value = offset
    }

    private companion object {
        const val KEY = "clock_offset_minutes"
    }
}

/** What the Design Lab's reminder tools do (PLAN Phase 3). */
class DebugTools @Inject constructor(
    private val coordinator: ReminderCoordinator,
    private val updateSettings: UpdateSettings,
    settingsRepository: SettingsRepository,
    private val shift: DebugClockShift,
    private val scheduler: ReminderScheduler,
    private val intake: IntakeRepository,
    private val events: ReminderEventRepository,
    private val goals: GoalRepository,
    private val transactions: TransactionRunner,
    private val clock: Clock
) {
    val settings: Flow<UserSettings> = settingsRepository.settings
    val clockOffset: StateFlow<Duration> = shift.offset

    fun now(): Instant = clock.instant()

    suspend fun fire(style: AlertStyle) = coordinator.fireNow(style)

    suspend fun setEveryMinute(on: Boolean) {
        val interval = Duration.ofMinutes(if (on) 1 else DEFAULT_INTERVAL_MINUTES)
        updateSettings { it.copy(schedule = it.schedule.copy(interval = interval)) }
    }

    suspend fun shiftClock(by: Duration?) {
        shift.set(if (by == null) Duration.ZERO else shift.offset() + by)
        scheduler.reschedule()
    }

    /** Adds 90 days of history before today. Returns the number of drinks and reminders, or null if there's history. */
    suspend fun seed(): Pair<Int, Int>? {
        val today = clock.instant().atZone(clock.zone).toLocalDate()
        val first = today.minusDays(SEED_DAYS.toLong())
        if (intake.observeEntries(DateRange(first, today.minusDays(1))).first().isNotEmpty()) return null
        val s = settings.first()
        val goal = goals.goalFor(today)
        val days = SampleData.generate(today, clock.zone, s, goal.ml, SEED_DAYS, Random(today.toEpochDay()))
        transactions.inTransaction {
            // The first goal starts with the history, so the seeded days count against it.
            val earliest = goals.observeChanges().first().minByOrNull { it.effectiveFrom }
            if (earliest == null) {
                goals.save(GoalChange(effectiveFrom = first, goal = goal, changedAt = clock.instant()))
            } else if (earliest.effectiveFrom > first) {
                goals.deleteOn(earliest.effectiveFrom)
                goals.save(earliest.copy(id = 0, effectiveFrom = first))
            }
            days.forEach { day ->
                day.reminders.forEach { reminder ->
                    val id = events.add(reminder.event)
                    reminder.drink?.let { intake.add(it.copy(reminderEventId = id)) }
                }
                day.manual.forEach { intake.add(it) }
            }
        }
        scheduler.reschedule()
        val drinks = days.sumOf { day -> day.manual.size + day.reminders.count { it.drink != null } }
        return drinks to days.sumOf { it.reminders.size }
    }

    private companion object {
        const val SEED_DAYS = 90
        const val DEFAULT_INTERVAL_MINUTES = 60L
    }
}
