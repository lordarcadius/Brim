package com.vipuljha.brim.domain.usecase

import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.TransactionRunner
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Records the answer to an open reminder, then recomputes the alarm.
 *
 * - Drank logs the usual glass, linked to the reminder.
 * - Snoozed counts a snooze and waits [snooze] (default: the settings' snooze length).
 * - Skipped and Missed just close it. Missed isn't a response, so it records no response time.
 * - Returns false, changing nothing, when the reminder is unknown or already closed.
 */
class RespondToReminder @Inject constructor(
    private val events: ReminderEventRepository,
    private val intake: IntakeRepository,
    private val settings: SettingsRepository,
    private val transactions: TransactionRunner,
    private val scheduler: ReminderScheduler,
    private val clock: Clock
) {
    suspend operator fun invoke(eventId: Long, outcome: ReminderOutcome, snooze: Duration? = null): Boolean {
        require(outcome != ReminderOutcome.PENDING) { "PENDING is not a response" }
        val now = clock.instant()
        val current = settings.settings.first()
        val applied = transactions.inTransaction {
            val event = events.get(eventId)?.takeIf { it.isOpen } ?: return@inTransaction false
            when (outcome) {
                ReminderOutcome.DRANK -> {
                    intake.add(
                        IntakeEntry(
                            amount = current.glassSize,
                            timestamp = now,
                            zone = clock.zone,
                            source = IntakeSource.REMINDER,
                            reminderEventId = event.id
                        )
                    )
                    events.update(event.respond(outcome, now))
                }

                ReminderOutcome.SNOOZED -> {
                    val until = now + (snooze ?: current.alerts.defaultSnooze)
                    events.update(event.respond(outcome, now, snoozedUntil = until))
                }

                else -> events.update(event.respond(outcome, now))
            }
            true
        }
        if (applied) scheduler.reschedule()
        return applied
    }
}

/** The first response is kept, since response time measures how fast you reacted. */
internal fun ReminderEvent.respond(
    outcome: ReminderOutcome,
    at: Instant,
    snoozedUntil: Instant? = null
): ReminderEvent = when (outcome) {
    ReminderOutcome.SNOOZED -> copy(
        outcome = outcome,
        respondedAt = respondedAt ?: at,
        snoozeCount = snoozeCount + 1,
        snoozedUntil = snoozedUntil
    )

    ReminderOutcome.MISSED -> copy(outcome = outcome, snoozedUntil = null)

    else -> copy(outcome = outcome, respondedAt = respondedAt ?: at, snoozedUntil = null)
}
