package com.vipuljha.brim.model

import java.time.LocalDate

/** One day's drinks and reminders, oldest first, judged against the goal in effect that day. */
data class DaySummary(
    val date: LocalDate,
    val progress: DayProgress,
    val entries: List<IntakeEntry>,
    val events: List<ReminderEvent>
) {
    val total: Volume get() = progress.total
    val goal: Volume get() = progress.goal
}
