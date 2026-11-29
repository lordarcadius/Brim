package com.vipuljha.brim.domain.usecase

import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.TransactionRunner
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.Volume
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * Logs a drink you add yourself.
 *
 * - A drink logged while a reminder is open (and not before it fired) answers it as Drank and is linked to it.
 * - Any drink can move the next reminder (reset on drink), so the alarm is recomputed.
 */
class LogIntake @Inject constructor(
    private val intake: IntakeRepository,
    private val events: ReminderEventRepository,
    private val transactions: TransactionRunner,
    private val scheduler: ReminderScheduler,
    private val clock: Clock
) {
    suspend operator fun invoke(amount: Volume, at: Instant = clock.instant()): Long {
        val now = clock.instant()
        requireValidDrink(amount, at, now)
        val id = transactions.inTransaction {
            val open = events.openEvent()?.takeIf { at >= it.firedAt }
            val entryId = intake.add(
                IntakeEntry(amount = amount, timestamp = at, zone = clock.zone, reminderEventId = open?.id)
            )
            open?.let { events.update(it.respond(ReminderOutcome.DRANK, now)) }
            entryId
        }
        scheduler.reschedule()
        return id
    }
}

/** Takes back a drink right after logging it. A reminder it answered stays answered. */
class UndoLog @Inject constructor(private val intake: IntakeRepository, private val scheduler: ReminderScheduler) {
    /** With [amount] and [at], only deletes the drink if it's still exactly as logged (not edited since). */
    suspend operator fun invoke(entryId: Long, amount: Volume? = null, at: Instant? = null): Boolean {
        val entry = intake.get(entryId) ?: return false
        if (amount != null && entry.amount != amount) return false
        if (at != null && entry.timestamp != at) return false
        intake.delete(entryId)
        scheduler.reschedule()
        return true
    }
}

/** Deletes a drink and returns it, so [RestoreIntake] can undo the delete. */
class DeleteIntake @Inject constructor(private val intake: IntakeRepository, private val scheduler: ReminderScheduler) {
    suspend operator fun invoke(entryId: Long): IntakeEntry? {
        val entry = intake.get(entryId) ?: return null
        intake.delete(entryId)
        scheduler.reschedule()
        return entry
    }
}

class RestoreIntake @Inject constructor(
    private val intake: IntakeRepository,
    private val events: ReminderEventRepository,
    private val scheduler: ReminderScheduler
) {
    suspend operator fun invoke(entry: IntakeEntry) {
        val link = entry.reminderEventId?.takeIf { events.get(it) != null }
        intake.add(entry.copy(reminderEventId = link))
        scheduler.reschedule()
    }
}

/** Changes a drink's amount or time. A drink from a reminder stays linked to it. */
class EditIntake @Inject constructor(
    private val intake: IntakeRepository,
    private val scheduler: ReminderScheduler,
    private val clock: Clock
) {
    suspend operator fun invoke(entryId: Long, amount: Volume, at: Instant): Boolean {
        requireValidDrink(amount, at, clock.instant())
        val entry = intake.get(entryId) ?: return false
        val zone = if (at == entry.timestamp) entry.zone else clock.zone
        intake.update(entry.copy(amount = amount, timestamp = at, zone = zone))
        scheduler.reschedule()
        return true
    }

    /** [date] and [time] are wall-clock values in the phone's current zone. */
    suspend operator fun invoke(entryId: Long, amount: Volume, date: LocalDate, time: LocalTime): Boolean =
        invoke(entryId, amount, ZonedDateTime.of(date, time, clock.zone).toInstant())
}

internal fun requireValidDrink(amount: Volume, at: Instant, now: Instant) {
    require(amount > Volume.ZERO) { "a drink needs a positive amount, not $amount" }
    require(at <= now) { "a drink can't be logged in the future ($at is after $now)" }
}
