package com.vipuljha.brim.domain.reminders

import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Why the single pending alarm will fire (PLAN §5.6 "One alarm, idempotent"). */
enum class AlarmKind { REGULAR, SNOOZE, NAG, REPEEK, TIMEOUT, CLOSE }

/** The one alarm to set. [alarmClock] uses setAlarmClock, which the Alarm style needs. */
data class AlarmPlan(val at: Instant, val kind: AlarmKind, val eventId: Long?, val alarmClock: Boolean)

/** Which group of reminder titles fits the moment (DESIGN.md §7). */
enum class MessageContext { First, General, OnTrack, Behind, NearGoal, Snoozed, Last, Nag, MissedSeveral, GoalDone }

/** Pure reminder decisions. Android code carries them out. */
object ReminderEngine {
    /** Re-peeks and sticky re-posts share this budget, so one reminder never comes back more than three times. */
    const val MAX_REPOSTS = 3

    private val LAST_CALL: Duration = Duration.ofMinutes(15)

    /**
     * The earliest of: the next regular reminder, and whatever the open reminder still needs
     * (its snooze, a nag round, a re-peek, the alarm timeout, or closing it at the end of active hours).
     */
    fun plan(
        settings: UserSettings,
        now: Instant,
        zone: ZoneId,
        open: ReminderEvent?,
        lastFiredAt: Instant?,
        lastDrinkAt: Instant?,
        due: Boolean = false
    ): AlarmPlan? {
        val alarmClock = settings.alerts.style == AlertStyle.ALARM
        // Scheduling keeps a minute's lead so an overdue reminder doesn't fire instantly; when that
        // alarm then fires, the same reminder has to count as due rather than move another minute.
        // The next reminder counts from the latest alert of the open one, or the end of its snooze,
        // so neither a snooze nor a re-alert gets cut short by the regular schedule.
        val openNow = open?.takeIf { it.isOpen }
        val lastReminder = listOfNotNull(lastFiredAt, openNow?.lastAlertedAt, openNow?.snoozedUntil).maxOrNull()
        val regular = ReminderPlanner.nextRegular(
            settings.schedule,
            settings.pause,
            now,
            zone,
            lastReminder,
            lastDrinkAt,
            settings.scheduleChangedAt,
            lead = if (due) Duration.ZERO else ReminderPlanner.MIN_LEAD
        )?.let { AlarmPlan(it, AlarmKind.REGULAR, null, alarmClock) }
        val forOpen = open?.takeIf { it.isOpen }?.let { openPlan(settings, it, zone, alarmClock) }
        return listOfNotNull(regular, forOpen).minByOrNull { it.at }
    }

    private fun openPlan(settings: UserSettings, event: ReminderEvent, zone: ZoneId, alarmClock: Boolean): AlarmPlan {
        val windowEnd =
            ReminderPlanner.occurrenceContaining(settings.schedule, event.firedAt, zone)?.end ?: event.firedAt
        val last = event.lastAlertedAt ?: event.firedAt
        // A reminder alerted right at the end of active hours (a last-call snooze) gets a little time.
        val close = AlarmPlan(maxOf(windowEnd, last + LAST_CALL), AlarmKind.CLOSE, event.id, alarmClock = false)
        if (event.outcome == ReminderOutcome.SNOOZED) {
            val until = event.snoozedUntil ?: return close
            return AlarmPlan(until, AlarmKind.SNOOZE, event.id, alarmClock)
        }
        val alerts = settings.alerts
        val candidates = buildList {
            add(close)
            if (alerts.nag.enabled) {
                val next = last + alerts.nag.interval
                add(
                    AlarmPlan(
                        next,
                        if (event.nagRound <
                            alerts.nag.rounds
                        ) {
                            AlarmKind.NAG
                        } else {
                            AlarmKind.CLOSE
                        },
                        event.id,
                        alarmClock
                    )
                )
            }
            if (event.alertStyle == AlertStyle.STICKY_HEADS_UP && event.repostCount < MAX_REPOSTS) {
                add(AlarmPlan(last + alerts.rePeekInterval, AlarmKind.REPEEK, event.id, alarmClock = false))
            }
            if (event.alertStyle == AlertStyle.ALARM && event.escalationLevel == 0) {
                add(AlarmPlan(last + alerts.alarmTimeout, AlarmKind.TIMEOUT, event.id, alarmClock = true))
            }
        }
        // Anything due after active hours end becomes "close as missed at the end" instead.
        return candidates.map { if (it.kind != AlarmKind.CLOSE && it.at > windowEnd) close else it }.minBy { it.at }
    }

    fun messageContext(
        kind: AlarmKind,
        totalMl: Int,
        goalMl: Int,
        glassMl: Int,
        firstToday: Boolean,
        missedToday: Int,
        lastOfDay: Boolean,
        dayElapsed: Float
    ): MessageContext {
        val expected = goalMl * dayElapsed.coerceIn(0f, 1f)
        return when {
            kind == AlarmKind.NAG -> MessageContext.Nag
            kind == AlarmKind.SNOOZE -> MessageContext.Snoozed
            totalMl >= goalMl -> MessageContext.GoalDone
            lastOfDay -> MessageContext.Last
            goalMl - totalMl <= glassMl -> MessageContext.NearGoal
            missedToday >= 2 -> MessageContext.MissedSeveral
            firstToday -> MessageContext.First
            totalMl < expected * 0.6f -> MessageContext.Behind
            totalMl >= expected -> MessageContext.OnTrack
            else -> MessageContext.General
        }
    }
}
