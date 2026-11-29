package com.vipuljha.brim.domain

import com.vipuljha.brim.model.BackupImportResult
import com.vipuljha.brim.model.DailyTotal
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.HourlyTotal
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderStats
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Days are local days stored with each row; a null range means all time. */
interface IntakeRepository {
    /** Oldest first. */
    fun observeEntries(range: DateRange): Flow<List<IntakeEntry>>

    /** Newest first. */
    fun observeAllEntries(): Flow<List<IntakeEntry>>

    fun observeTotal(day: LocalDate): Flow<Volume>

    /** Only days that have drinks, each with the goal in effect that day. */
    fun observeDailyProgress(range: DateRange?): Flow<List<DayProgress>>

    /** Only days that have drinks, oldest first. */
    fun observeDailyTotals(): Flow<List<DailyTotal>>

    /** Only hours that have drinks. */
    fun observeHourlyTotals(range: DateRange?): Flow<List<HourlyTotal>>

    suspend fun get(id: Long): IntakeEntry?

    suspend fun latest(): IntakeEntry?

    /** Inserts the entry, keeping its id when it isn't 0, and returns the id. */
    suspend fun add(entry: IntakeEntry): Long

    suspend fun update(entry: IntakeEntry)

    suspend fun delete(id: Long)
}

interface ReminderEventRepository {
    /** Oldest first. */
    fun observeEvents(range: DateRange): Flow<List<ReminderEvent>>

    /** Newest first. */
    fun observeAllEvents(): Flow<List<ReminderEvent>>

    fun observeStats(range: DateRange?): Flow<ReminderStats>

    suspend fun get(id: Long): ReminderEvent?

    suspend fun latest(): ReminderEvent?

    /** The newest event that is still alerting or waiting for a snooze. */
    suspend fun openEvent(): ReminderEvent?

    suspend fun add(event: ReminderEvent): Long

    suspend fun update(event: ReminderEvent)
}

/**
 * The goal for a day is the change with the latest start on or before it. Days before the first
 * change use the first change's goal, and with no changes at all the default goal applies.
 */
interface GoalRepository {
    /** Oldest first. */
    fun observeChanges(): Flow<List<GoalChange>>

    fun observeGoalFor(day: LocalDate): Flow<Volume>

    suspend fun goalFor(day: LocalDate): Volume

    suspend fun changeOn(day: LocalDate): GoalChange?

    /** The latest change that started before [day]. */
    suspend fun latestBefore(day: LocalDate): GoalChange?

    /** Saves the change, replacing any change that starts on the same day. */
    suspend fun save(change: GoalChange)

    suspend fun deleteOn(day: LocalDate)
}

interface SettingsRepository {
    val settings: Flow<UserSettings>

    /** Atomically replaces the settings and returns what was stored. */
    suspend fun update(transform: (UserSettings) -> UserSettings): UserSettings
}

interface UserDataRepository {
    /** Everything (drinks, reminders, goals and settings) as a versioned JSON document. */
    suspend fun exportBackup(): String

    /** Replaces everything with the backup's contents, or changes nothing if it's rejected. */
    suspend fun importBackup(json: String): BackupImportResult

    /** Deletes all drinks, reminders and goals, and resets settings to their defaults. */
    suspend fun eraseAll()
}

interface TransactionRunner {
    /** Runs [block] atomically against the database. */
    suspend fun <R> inTransaction(block: suspend () -> R): R
}

/** Recomputes the single pending reminder alarm from stored state. */
interface ReminderScheduler {
    suspend fun reschedule()
}
