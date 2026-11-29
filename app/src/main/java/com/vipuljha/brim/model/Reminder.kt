package com.vipuljha.brim.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class ReminderOutcome { PENDING, SNOOZED, DRANK, SKIPPED, MISSED }

enum class AlertStyle { HEADS_UP, STICKY, STICKY_HEADS_UP, FULL_SCREEN, ALARM }

data class ReminderEvent(
    val id: Long = 0,
    val scheduledAt: Instant,
    val firedAt: Instant,
    /** The base style the reminder was raised with; escalation is tracked separately. */
    val alertStyle: AlertStyle,
    val outcome: ReminderOutcome = ReminderOutcome.PENDING,
    val respondedAt: Instant? = null,
    val snoozeCount: Int = 0,
    val escalationLevel: Int = 0,
    val nagRound: Int = 0,
    val repostCount: Int = 0,
    val lastAlertedAt: Instant? = null,
    val snoozedUntil: Instant? = null,
    val zone: ZoneId
) {
    /** Alerting, or snoozed and waiting to alert again. A snooze with no follow-up is final. */
    val isOpen: Boolean
        get() = outcome == ReminderOutcome.PENDING ||
            (outcome == ReminderOutcome.SNOOZED && snoozedUntil != null)

    val localDate: LocalDate get() = firedAt.atZone(zone).toLocalDate()
    val localMinuteOfDay: Int get() = firedAt.atZone(zone).toLocalTime().minuteOfDay()
}
