package com.vipuljha.brim.feature.home

import com.vipuljha.brim.ui.TimelineItem
import com.vipuljha.brim.ui.format.Greeting
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.collections.immutable.persistentListOf

/** Fake Home states matching the design canvas, for previews, screenshots and the Design Lab. */
object HomeSamples {
    private val date = LocalDate.of(2026, 11, 29)

    private val todayRows = persistentListOf(
        TimelineItem.Drink(7, LocalTime.of(13, 48), 250, fromReminder = true),
        TimelineItem.Missed(6, LocalTime.of(13, 20)),
        TimelineItem.Drink(5, LocalTime.of(12, 40), 420, fromReminder = false),
        TimelineItem.Drink(4, LocalTime.of(11, 0), 250, fromReminder = true),
        TimelineItem.Snoozed(3, LocalTime.of(10, 50), 10),
        TimelineItem.Drink(2, LocalTime.of(9, 15), 330, fromReminder = false),
        TimelineItem.Drink(1, LocalTime.of(8, 10), 250, fromReminder = true)
    )

    val typical = HomeUiState(
        date = date,
        greeting = Greeting.Afternoon,
        intakeMl = 1500,
        goalMl = 2000,
        next = NextReminder.At(LocalTime.of(15, 0), minutesUntil = 72),
        streakDays = 6,
        streakDots = 6,
        today = todayRows
    )

    val justLogged = typical.copy(undoMl = 250, splashKey = 1)

    val empty = HomeUiState(
        date = LocalDate.of(2026, 11, 30),
        greeting = Greeting.Morning,
        intakeMl = 0,
        goalMl = 2000,
        next = NextReminder.At(LocalTime.of(8, 30), minutesUntil = 25),
        streakDays = 0,
        streakDots = 0
    )

    val goalReached = typical.copy(greeting = Greeting.Evening, intakeMl = 2000, streakDays = 7, streakDots = 7)

    val paused = typical.copy(
        intakeMl = 1250,
        banner = HomeBanner.Paused(PauseEnd.At(LocalTime.of(15, 30))),
        next = NextReminder.Paused(PauseEnd.At(LocalTime.of(15, 30)))
    )

    val attention = typical.copy(
        intakeMl = 1250,
        banner = HomeBanner.Attention(ReliabilityIssue.ExactAlarmsOff),
        next = NextReminder.At(LocalTime.of(14, 30), minutesUntil = 42, mayBeLate = true)
    )
}
