package com.vipuljha.brim.ui.format

import java.text.NumberFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

const val ML_PER_US_FL_OZ = 29.5735

/** The number part of an amount: "1,500" in ml, "50.7" in fl oz. */
fun formatAmount(ml: Int, ounces: Boolean, locale: Locale = Locale.getDefault()): String {
    val format = NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = if (ounces) 1 else 0
        minimumFractionDigits = 0
    }
    return format.format(if (ounces) ml / ML_PER_US_FL_OZ else ml.toDouble())
}

/** Litres with at most one decimal, for monthly and all-time totals. */
fun formatLitres(ml: Int, locale: Locale = Locale.getDefault()): String =
    NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }.format(ml / 1000.0)

fun formatTime(time: LocalTime, is24Hour: Boolean, locale: Locale = Locale.getDefault()): String =
    time.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale))

/** Minutes as (hours, minutes). */
fun splitDuration(totalMinutes: Int): Pair<Int, Int> = totalMinutes / 60 to totalMinutes % 60

enum class Greeting { Morning, Afternoon, Evening }

fun greetingFor(time: LocalTime): Greeting = when (time.hour) {
    in 5..11 -> Greeting.Morning
    in 12..17 -> Greeting.Afternoon
    else -> Greeting.Evening
}
