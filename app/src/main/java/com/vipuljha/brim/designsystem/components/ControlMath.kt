package com.vipuljha.brim.designsystem.components

import kotlin.math.roundToInt

fun clampStep(value: Int, delta: Int, min: Int, max: Int): Int = (value + delta).coerceIn(min, max)

fun snapToStep(raw: Float, step: Int, min: Int, max: Int): Int = ((raw / step).roundToInt() * step).coerceIn(min, max)

fun minuteWheelValues(step: Int = 5): List<Int> = (0 until 60 step step).toList()

fun hourWheelValues(is24Hour: Boolean): List<Int> = if (is24Hour) (0..23).toList() else listOf(12) + (1..11).toList()

/** A filled span of the 24 h bar, as fractions of the day. */
data class DayWindowSegment(val start: Float, val end: Float)

fun windowSegments(startMinute: Int, endMinute: Int): List<DayWindowSegment> {
    val day = 1440f
    return if (endMinute > startMinute) {
        listOf(DayWindowSegment(startMinute / day, endMinute / day))
    } else {
        listOf(DayWindowSegment(0f, endMinute / day), DayWindowSegment(startMinute / day, 1f))
    }
}
