package com.vipuljha.brim.testing

import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.Volume
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

fun day(month: Int, dayOfMonth: Int, year: Int = 2026): LocalDate = LocalDate.of(year, month, dayOfMonth)

fun at(date: LocalDate, hour: Int, minute: Int = 0, zone: ZoneId = TEST_ZONE): Instant =
    date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()

fun intakeEntry(
    ml: Int = 250,
    timestamp: Instant = at(day(11, 29), 9),
    id: Long = 0,
    source: IntakeSource = IntakeSource.MANUAL,
    reminderEventId: Long? = null,
    zone: ZoneId = TEST_ZONE
) = IntakeEntry(
    id = id,
    amount = Volume(ml),
    timestamp = timestamp,
    zone = zone,
    source = source,
    reminderEventId = reminderEventId
)

fun reminderEvent(
    firedAt: Instant = at(day(11, 29), 10),
    id: Long = 0,
    outcome: ReminderOutcome = ReminderOutcome.PENDING,
    respondedAt: Instant? = null,
    snoozeCount: Int = 0,
    snoozedUntil: Instant? = null,
    style: AlertStyle = AlertStyle.HEADS_UP,
    zone: ZoneId = TEST_ZONE
) = ReminderEvent(
    id = id,
    scheduledAt = firedAt,
    firedAt = firedAt,
    alertStyle = style,
    outcome = outcome,
    respondedAt = respondedAt,
    snoozeCount = snoozeCount,
    lastAlertedAt = firedAt,
    snoozedUntil = snoozedUntil,
    zone = zone
)

fun goalChange(from: LocalDate, ml: Int, id: Long = 0) =
    GoalChange(id = id, effectiveFrom = from, goal = Volume(ml), changedAt = at(from, 8))
