package com.vipuljha.brim.designlab

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Test

class SampleDataTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 11, 29)
    private val settings = UserSettings(onboardingCompleted = true)

    private fun generate(seed: Int = 7) =
        SampleData.generate(today, zone, settings, goalMl = 2000, random = Random(seed))

    @Test
    fun coversTheNinetyDaysBeforeToday_andLeavesTodayAlone() {
        val days = generate().map { it.date }

        assertThat(days).hasSize(90)
        assertThat(days.first()).isEqualTo(today.minusDays(90))
        assertThat(days.last()).isEqualTo(today.minusDays(1))
    }

    @Test
    fun everythingHappensDuringActiveHours() {
        val window = settings.schedule.window
        val times = generate().flatMap { day ->
            day.manual.map { it.timestamp } + day.reminders.map { it.event.firedAt }
        }.map { it.atZone(zone).toLocalTime() }

        assertThat(times).isNotEmpty()
        assertThat(times.all { it >= window.start && it <= window.end.plusMinutes(30) }).isTrue()
    }

    @Test
    fun aDrankReminderCarriesItsDrink_andOthersDont() {
        val reminders = generate().flatMap { it.reminders }

        reminders.forEach { reminder ->
            if (reminder.event.outcome == ReminderOutcome.DRANK) {
                assertThat(reminder.drink!!.source).isEqualTo(IntakeSource.REMINDER)
                assertThat(reminder.drink.timestamp).isEqualTo(reminder.event.respondedAt)
            } else {
                assertThat(reminder.drink).isNull()
            }
        }
        assertThat(reminders.map { it.event.outcome }.toSet())
            .containsAtLeast(ReminderOutcome.DRANK, ReminderOutcome.SKIPPED, ReminderOutcome.MISSED)
    }

    @Test
    fun daysVary_soChartsAndStreaksHaveSomethingToShow() {
        val totals = generate().map { day ->
            day.manual.sumOf { it.amount.ml } + day.reminders.sumOf { it.drink?.amount?.ml ?: 0 }
        }

        assertThat(totals.count { it >= 2000 }).isAtLeast(30)
        assertThat(totals.count { it in 1 until 2000 }).isAtLeast(10)
    }

    @Test
    fun theSameSeedGivesTheSameData() {
        assertThat(generate(3)).isEqualTo(generate(3))
        assertThat(generate(3)).isNotEqualTo(generate(4))
    }

    @Test
    fun aWindowPastMidnightStillWorks() {
        val night = settings.copy(
            schedule = settings.schedule.copy(
                window = settings.schedule.window.copy(start = LocalTime.of(14, 0), end = LocalTime.of(2, 0))
            )
        )
        val days = SampleData.generate(today, zone, night, goalMl = 2000, random = Random(1))

        assertThat(days.flatMap { it.reminders }).isNotEmpty()
    }
}
