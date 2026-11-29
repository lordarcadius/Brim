package com.vipuljha.brim.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.vipuljha.brim.R
import com.vipuljha.brim.ui.format.remindersPerDay
import java.time.LocalTime

val StandardIntervals = listOf(30, 60, 90, 120, 180)

/** "1 hour" (chips) or "1 h" (compact chips). */
@Composable
fun intervalLabel(minutes: Int, short: Boolean = false): String = when (minutes) {
    30 -> stringResource(if (short) R.string.interval_short_30 else R.string.interval_30)
    60 -> stringResource(if (short) R.string.interval_short_60 else R.string.interval_60)
    90 -> stringResource(if (short) R.string.interval_short_90 else R.string.interval_90)
    120 -> stringResource(if (short) R.string.interval_short_120 else R.string.interval_120)
    180 -> stringResource(if (short) R.string.interval_short_180 else R.string.interval_180)
    else -> stringResource(R.string.interval_every_custom, minutes)
}

@Composable
fun everyPhrase(minutes: Int): String = when (minutes) {
    30 -> stringResource(R.string.every_30)
    60 -> stringResource(R.string.every_60)
    90 -> stringResource(R.string.every_90)
    120 -> stringResource(R.string.every_120)
    180 -> stringResource(R.string.every_180)
    else -> pluralStringResource(R.plurals.every_custom, minutes, minutes)
}

/** "About 16 reminders a day, every hour from 07:30 to 22:30. None while you sleep." */
@Composable
fun reminderSummary(start: LocalTime, end: LocalTime, intervalMinutes: Int): String {
    val count = remindersPerDay(start, end, intervalMinutes)
    return pluralStringResource(
        R.plurals.reminder_summary,
        count,
        count,
        everyPhrase(intervalMinutes),
        timeText(start),
        timeText(end)
    )
}
