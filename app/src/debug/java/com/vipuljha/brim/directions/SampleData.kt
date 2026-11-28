package com.vipuljha.brim.directions

// Hard-coded state for the Step A design directions only. Deleted once a direction is chosen.

enum class Outcome { Drank, Snoozed, Missed }

data class TimelineItem(val time: String, val label: String, val outcome: Outcome)

data class SampleDay(
    val intakeLabel: String = "1,250",
    val goalLabel: String = "2,000",
    val remainingLabel: String = "750",
    val progress: Float = 0.625f,
    val nextReminderMinutes: Int = 42,
    val nextReminderTime: String = "15:30",
    val glassLabel: String = "250",
    val quickAdd: List<String> = listOf("150", "330", "500"),
    val streakDays: Int = 6,
    val timeline: List<TimelineItem> = listOf(
        TimelineItem("07:40", "250 ml · reminder", Outcome.Drank),
        TimelineItem("09:15", "330 ml", Outcome.Drank),
        TimelineItem("10:50", "Snoozed 10 min", Outcome.Snoozed),
        TimelineItem("11:00", "250 ml · reminder", Outcome.Drank),
        TimelineItem("13:20", "Missed", Outcome.Missed),
        TimelineItem("14:05", "420 ml", Outcome.Drank)
    )
)

data class SampleAlert(
    val time: String = "14:48",
    val glassLabel: String = "250",
    val progressLine: String = "1,250 of 2,000 ml so far",
    val snoozeMinutes: List<Int> = listOf(5, 10, 15, 30),
    val defaultSnooze: Int = 10,
    val progress: Float = 0.625f
)
