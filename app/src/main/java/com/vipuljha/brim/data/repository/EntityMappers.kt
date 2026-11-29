package com.vipuljha.brim.data.repository

import com.vipuljha.brim.data.database.GoalChangeEntity
import com.vipuljha.brim.data.database.IntakeEntryEntity
import com.vipuljha.brim.data.database.ReminderEventEntity
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.Volume
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun IntakeEntry.toEntity() = IntakeEntryEntity(
    id = id,
    amountMl = amount.ml,
    timestampUtc = timestamp.toEpochMilli(),
    zoneId = zone.id,
    localEpochDay = localDate.toEpochDay(),
    localMinuteOfDay = localMinuteOfDay,
    source = source.name,
    reminderEventId = reminderEventId
)

internal fun IntakeEntryEntity.toModel() = IntakeEntry(
    id = id,
    amount = Volume(amountMl),
    timestamp = Instant.ofEpochMilli(timestampUtc),
    zone = ZoneId.of(zoneId),
    source = IntakeSource.valueOf(source),
    reminderEventId = reminderEventId
)

internal fun ReminderEvent.toEntity() = ReminderEventEntity(
    id = id,
    scheduledAtUtc = scheduledAt.toEpochMilli(),
    firedAtUtc = firedAt.toEpochMilli(),
    alertStyle = alertStyle.name,
    outcome = outcome.name,
    respondedAtUtc = respondedAt?.toEpochMilli(),
    snoozeCount = snoozeCount,
    escalationLevel = escalationLevel,
    nagRound = nagRound,
    repostCount = repostCount,
    lastAlertedAtUtc = lastAlertedAt?.toEpochMilli(),
    snoozedUntilUtc = snoozedUntil?.toEpochMilli(),
    zoneId = zone.id,
    localEpochDay = localDate.toEpochDay(),
    localMinuteOfDay = localMinuteOfDay
)

internal fun ReminderEventEntity.toModel() = ReminderEvent(
    id = id,
    scheduledAt = Instant.ofEpochMilli(scheduledAtUtc),
    firedAt = Instant.ofEpochMilli(firedAtUtc),
    alertStyle = AlertStyle.valueOf(alertStyle),
    outcome = ReminderOutcome.valueOf(outcome),
    respondedAt = respondedAtUtc?.let(Instant::ofEpochMilli),
    snoozeCount = snoozeCount,
    escalationLevel = escalationLevel,
    nagRound = nagRound,
    repostCount = repostCount,
    lastAlertedAt = lastAlertedAtUtc?.let(Instant::ofEpochMilli),
    snoozedUntil = snoozedUntilUtc?.let(Instant::ofEpochMilli),
    zone = ZoneId.of(zoneId)
)

internal fun GoalChange.toEntity() = GoalChangeEntity(
    id = id,
    effectiveFromEpochDay = effectiveFrom.toEpochDay(),
    goalMl = goal.ml,
    changedAtUtc = changedAt.toEpochMilli()
)

internal fun GoalChangeEntity.toModel() = GoalChange(
    id = id,
    effectiveFrom = LocalDate.ofEpochDay(effectiveFromEpochDay),
    goal = Volume(goalMl),
    changedAt = Instant.ofEpochMilli(changedAtUtc)
)

/** Epoch-day bounds for SQL; a null range spans all time. */
internal val DateRange?.fromDay: Long get() = this?.start?.toEpochDay() ?: Long.MIN_VALUE
internal val DateRange?.toDay: Long get() = this?.endInclusive?.toEpochDay() ?: Long.MAX_VALUE
