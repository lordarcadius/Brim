package com.vipuljha.brim.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.vipuljha.brim.R
import com.vipuljha.brim.ui.format.formatAmount
import com.vipuljha.brim.ui.format.formatTime
import com.vipuljha.brim.ui.format.splitDuration
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Whether times show as 24-hour. Tests and previews can override it. */
val LocalIs24Hour = staticCompositionLocalOf<Boolean?> { null }

@Composable
@ReadOnlyComposable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

@Composable
fun is24Hour(): Boolean = LocalIs24Hour.current ?: DateFormat.is24HourFormat(LocalContext.current)

@Composable
fun unitLabel(ounces: Boolean): String = stringResource(if (ounces) R.string.unit_fl_oz else R.string.unit_ml)

/** "1,500 ml" or "50.7 fl oz". */
@Composable
fun volumeText(ml: Int, ounces: Boolean): String =
    stringResource(R.string.volume_format, formatAmount(ml, ounces, currentLocale()), unitLabel(ounces))

@Composable
fun amountText(ml: Int, ounces: Boolean): String = formatAmount(ml, ounces, currentLocale())

@Composable
fun timeText(time: LocalTime): String = formatTime(time, is24Hour(), currentLocale())

/** "1 h 12 min", "42 min" or "2 h". */
@Composable
fun durationText(minutes: Int): String {
    val (h, m) = splitDuration(minutes)
    return when {
        h == 0 -> stringResource(R.string.duration_min, m)
        m == 0 -> stringResource(R.string.duration_h, h)
        else -> stringResource(R.string.duration_h_min, h, m)
    }
}

/** "Sunday, 29 November" in the user's locale order. */
@Composable
fun dayHeaderText(date: LocalDate): String {
    val locale = currentLocale()
    val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** "Mon 23 Nov" style short date. */
@Composable
fun shortDateText(date: LocalDate): String {
    val locale = currentLocale()
    val pattern = DateFormat.getBestDateTimePattern(locale, "EEEdMMM")
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** "Monday", in the user's language. */
@Composable
fun dayName(day: DayOfWeek): String = day.getDisplayName(java.time.format.TextStyle.FULL, currentLocale())
