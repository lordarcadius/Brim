package com.vipuljha.brim.ui.format

import java.time.Duration
import java.time.LocalTime

/** Reminders in one window: the first lands at the start, the last no later than the end (both inclusive). */
fun remindersPerDay(start: LocalTime, end: LocalTime, intervalMinutes: Int): Int {
    var minutes = Duration.between(start, end).toMinutes()
    if (minutes <= 0) minutes += 24 * 60
    return (minutes / intervalMinutes).toInt() + 1
}
