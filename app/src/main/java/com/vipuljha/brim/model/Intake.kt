package com.vipuljha.brim.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class IntakeSource { MANUAL, REMINDER }

data class IntakeEntry(
    val id: Long = 0,
    val amount: Volume,
    val timestamp: Instant,
    val zone: ZoneId,
    val source: IntakeSource = IntakeSource.MANUAL,
    val reminderEventId: Long? = null
) {
    val localDate: LocalDate get() = timestamp.atZone(zone).toLocalDate()
    val localMinuteOfDay: Int get() = timestamp.atZone(zone).toLocalTime().minuteOfDay()
}

internal fun java.time.LocalTime.minuteOfDay() = hour * 60 + minute
