package com.vipuljha.brim.designlab

import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/** Believable history for trying the charts, streaks and stats. Debug builds only. */
object SampleData {
    data class Reminder(val event: ReminderEvent, val drink: IntakeEntry?)

    data class Day(val date: LocalDate, val reminders: List<Reminder>, val manual: List<IntakeEntry>)

    /** The [days] before [today], oldest first. Today is left alone so it stays real. */
    fun generate(
        today: LocalDate,
        zone: ZoneId,
        settings: UserSettings,
        goalMl: Int,
        days: Int = 90,
        random: Random = Random(7)
    ): List<Day> = (days downTo 1).map { day(today.minusDays(it.toLong()), zone, settings, goalMl, random) }

    private fun day(date: LocalDate, zone: ZoneId, settings: UserSettings, goalMl: Int, random: Random): Day {
        val window = settings.schedule.window
        val start = date.atTime(window.start).atZone(zone).toInstant()
        val end = (if (window.crossesMidnight) date.plusDays(1) else date).atTime(window.end).atZone(zone).toInstant()
        // A few blank days, like days the app was forgotten.
        if (random.nextFloat() < BLANK_DAY) return Day(date, emptyList(), emptyList())

        val effort = random.nextDouble(0.6, 1.35)
        val target = (goalMl * effort).toInt()
        val reminders = if (date.dayOfWeek in settings.schedule.days) {
            reminders(start, end, settings, zone, effort, target, random)
        } else {
            emptyList()
        }
        var total = reminders.sumOf { it.drink?.amount?.ml ?: 0 }
        val manual = mutableListOf<IntakeEntry>()
        val length = Duration.between(start, end).toMillis()
        while (total < target && manual.size < MAX_MANUAL) {
            val amount = settings.quickAddSizes.random(random)
            val at = start.plusMillis((random.nextDouble() * length).toLong())
            manual += IntakeEntry(amount = amount, timestamp = at, zone = zone)
            total += amount.ml
        }
        return Day(date, reminders, manual.sortedBy { it.timestamp })
    }

    private fun reminders(
        start: Instant,
        end: Instant,
        settings: UserSettings,
        zone: ZoneId,
        effort: Double,
        targetMl: Int,
        random: Random
    ): List<Reminder> {
        val interval = maxOf(settings.schedule.interval, MIN_INTERVAL)
        var total = 0
        return generateSequence(start) { it.plus(interval) }.takeWhile { it <= end }.map { at ->
            val base = ReminderEvent(
                scheduledAt = at,
                firedAt = at,
                alertStyle = settings.alerts.style,
                lastAlertedAt = at,
                zone = zone
            )
            // Once the day's target is met, people mostly let reminders go.
            val drankChance = if (total >= targetMl) 0.05 else 0.45 + 0.35 * ((effort - 0.6) / 0.75)
            val roll = random.nextDouble()
            when {
                roll < drankChance -> drank(base, minutes(random, 1, 10), snoozes = 0, settings, zone)

                roll < drankChance + 0.1 -> drank(base, minutes(random, 10, 25), snoozes = 1, settings, zone)

                roll < drankChance + 0.18 -> Reminder(
                    base.copy(outcome = ReminderOutcome.SKIPPED, respondedAt = at.plus(minutes(random, 1, 5))),
                    null
                )

                else -> Reminder(base.copy(outcome = ReminderOutcome.MISSED), null)
            }.also { total += it.drink?.amount?.ml ?: 0 }
        }.toList()
    }

    private fun drank(
        base: ReminderEvent,
        after: Duration,
        snoozes: Int,
        settings: UserSettings,
        zone: ZoneId
    ): Reminder {
        val at = base.firedAt.plus(after)
        val event = base.copy(outcome = ReminderOutcome.DRANK, respondedAt = at, snoozeCount = snoozes)
        return Reminder(
            event,
            IntakeEntry(amount = settings.glassSize, timestamp = at, zone = zone, source = IntakeSource.REMINDER)
        )
    }

    private fun minutes(random: Random, from: Int, until: Int): Duration =
        Duration.ofSeconds(random.nextLong(from * 60L, until * 60L))

    private const val BLANK_DAY = 0.04f
    private const val MAX_MANUAL = 20
    private val MIN_INTERVAL: Duration = Duration.ofMinutes(30)
}
