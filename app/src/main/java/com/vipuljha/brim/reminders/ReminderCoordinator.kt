package com.vipuljha.brim.reminders

import android.content.Context
import com.vipuljha.brim.R
import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.reminders.AlarmKind
import com.vipuljha.brim.domain.reminders.MessageContext
import com.vipuljha.brim.domain.reminders.ReminderAction
import com.vipuljha.brim.domain.reminders.ReminderEngine
import com.vipuljha.brim.domain.reminders.ReminderPlanner
import com.vipuljha.brim.domain.reminders.ReminderResponder
import com.vipuljha.brim.domain.usecase.RespondToReminder
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.ReminderEvent
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.ui.format.formatAmount
import com.vipuljha.brim.ui.format.formatTime
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * Carries out what the reminder engine decides: raises reminders, re-alerts, closes them,
 * and answers Drank and Later from notifications or the alert screen.
 */
@Singleton
class ReminderCoordinator @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val events: ReminderEventRepository,
    private val intake: IntakeRepository,
    private val goals: GoalRepository,
    private val respond: RespondToReminder,
    private val notifications: ReminderNotifications,
    private val scheduler: AlarmScheduler,
    private val device: DeviceStatusSource,
    private val clock: Clock
) : ReminderResponder {
    override suspend fun respond(action: ReminderAction, eventId: Long, snoozeMinutes: Int?) =
        onAction(action, eventId, snoozeMinutes)

    /** Handles everything that is due now, then sets the next alarm. The alarm's own extras are only a hint. */
    suspend fun onAlarm() {
        repeat(MAX_STEPS) {
            val plan = scheduler.currentPlan(due = true) ?: return@repeat
            if (plan.at > clock.instant().plus(TOLERANCE)) return@repeat
            handle(plan.kind, plan.eventId)
        }
        scheduler.reschedule()
    }

    /** Debug builds: raise a regular reminder right now, whatever the schedule says. */
    suspend fun fireNow(style: AlertStyle? = null) {
        handle(AlarmKind.REGULAR, null, style)
        scheduler.reschedule()
    }

    suspend fun onAction(action: ReminderAction, eventId: Long, snoozeMinutes: Int? = null) {
        val s = settings.settings.first()
        val event = events.get(eventId) ?: return scheduler.reschedule()
        if (!event.isOpen) return scheduler.reschedule()
        when (action) {
            ReminderAction.DRANK -> {
                if (!respond(eventId, ReminderOutcome.DRANK)) return scheduler.reschedule()
                val (total, goal) = today()
                val next = scheduler.currentPlan()?.takeIf { it.kind == AlarmKind.REGULAR }?.at
                notifications.confirm(
                    context.getString(R.string.notif_logged, volume(s.glassSize.ml, s)),
                    if (next != null) {
                        context.getString(
                            R.string.notif_logged_body_next,
                            volume(total, s),
                            volume(goal, s),
                            time(next)
                        )
                    } else {
                        context.getString(R.string.notif_logged_body, volume(total, s), volume(goal, s))
                    }
                )
            }

            ReminderAction.LATER -> {
                val snooze = Duration.ofMinutes((snoozeMinutes ?: s.alerts.defaultSnooze.toMinutes().toInt()).toLong())
                val target = ReminderPlanner.snoozeTarget(s.schedule, clock.instant(), snooze, clock.zone)
                if (target != null) {
                    respond(eventId, ReminderOutcome.SNOOZED, Duration.between(clock.instant(), target))
                    notifications.confirm(context.getString(R.string.notif_snoozed, time(target)), "")
                } else {
                    // No room before active hours end: the snooze is final (PLAN §5.4).
                    respond(eventId, ReminderOutcome.SNOOZED)
                    events.get(eventId)?.let { events.update(it.copy(snoozedUntil = null)) }
                    notifications.cancel()
                }
            }

            ReminderAction.DISMISSED -> {
                val sticky = event.alertStyle == AlertStyle.STICKY || event.alertStyle == AlertStyle.STICKY_HEADS_UP
                if (s.alerts.stickyRepost && sticky && event.repostCount < ReminderEngine.MAX_REPOSTS) {
                    repost(eventId, s)
                } else {
                    respond(eventId, ReminderOutcome.SKIPPED)
                }
            }
        }
        scheduler.reschedule()
    }

    /** Puts a swiped sticky reminder back, quietly, after a short pause (PLAN D-27). */
    private suspend fun repost(eventId: Long, s: UserSettings) {
        delay(REPOST_DELAY)
        val event = events.get(eventId)?.takeIf { it.isOpen } ?: return
        val updated = event.copy(repostCount = event.repostCount + 1)
        events.update(updated)
        alert(updated, updated.alertStyle, AlarmKind.REGULAR, s, sound = false)
    }

    private suspend fun handle(kind: AlarmKind, eventId: Long?, styleOverride: AlertStyle? = null) {
        val s = settings.settings.first()
        val now = clock.instant()
        when (kind) {
            AlarmKind.REGULAR -> {
                events.openEvent()?.let { close(it) }
                val style = styleOverride ?: s.alerts.style
                val event =
                    ReminderEvent(
                        scheduledAt = now,
                        firedAt = now,
                        alertStyle = style,
                        lastAlertedAt = now,
                        zone = clock.zone
                    )
                val id = events.add(event)
                alert(event.copy(id = id), style, kind, s)
            }

            AlarmKind.SNOOZE -> openEvent(eventId)?.let { event ->
                val reopened = event.copy(
                    outcome = ReminderOutcome.PENDING,
                    snoozedUntil = null,
                    lastAlertedAt = now,
                    escalationLevel = ringAgain(event)
                )
                events.update(reopened)
                alert(reopened, reopened.alertStyle, kind, s)
            }

            AlarmKind.NAG -> openEvent(eventId)?.let { event ->
                val escalated = if (s.alerts.nag.escalate) escalate(event.alertStyle) else event.alertStyle
                val updated = event.copy(
                    nagRound = event.nagRound + 1,
                    lastAlertedAt = now,
                    escalationLevel = if (escalated != event.alertStyle) event.escalationLevel + 1 else ringAgain(event)
                )
                events.update(updated)
                alert(updated, escalated, kind, s)
            }

            AlarmKind.REPEEK -> openEvent(eventId)?.let { event ->
                val updated = event.copy(repostCount = event.repostCount + 1, lastAlertedAt = now)
                events.update(updated)
                alert(updated, event.alertStyle, kind, s)
            }

            AlarmKind.TIMEOUT -> openEvent(eventId)?.let { event ->
                // The alarm stops ringing and turns into a quiet reminder that stays (PLAN §5.6).
                val updated = event.copy(escalationLevel = 1)
                events.update(updated)
                alert(updated, AlertStyle.STICKY, kind, s, sound = false)
            }

            AlarmKind.CLOSE -> openEvent(eventId)?.let { close(it) }
        }
    }

    /** An Alarm that rings again gets its timeout back; for it, the escalation level marks "timed out". */
    private fun ringAgain(event: ReminderEvent): Int =
        if (event.alertStyle == AlertStyle.ALARM) 0 else event.escalationLevel

    private suspend fun openEvent(id: Long?): ReminderEvent? = (
        id?.let {
            events.get(it)
        } ?: events.openEvent()
        )?.takeIf { it.isOpen }

    private suspend fun close(event: ReminderEvent) {
        events.update(event.copy(outcome = ReminderOutcome.MISSED, snoozedUntil = null))
        notifications.cancel()
    }

    /**
     * Notifications step up to full screen, and only with the permission (PLAN D-42). Escalation never
     * turns a reminder into the ringing Alarm style: that one is only ever chosen on purpose.
     */
    private fun escalate(style: AlertStyle): AlertStyle {
        if (!device.status.value.fullScreenAllowed) return style
        return when (style) {
            AlertStyle.HEADS_UP, AlertStyle.STICKY, AlertStyle.STICKY_HEADS_UP -> AlertStyle.FULL_SCREEN
            AlertStyle.FULL_SCREEN, AlertStyle.ALARM -> style
        }
    }

    private suspend fun alert(
        event: ReminderEvent,
        style: AlertStyle,
        kind: AlarmKind,
        s: UserSettings,
        sound: Boolean = true
    ) {
        // Full-screen styles without the permission fall back to a sticky heads-up (PLAN D-15).
        val shown = if ((style == AlertStyle.FULL_SCREEN || style == AlertStyle.ALARM) &&
            !device.status.value.fullScreenAllowed
        ) {
            AlertStyle.STICKY_HEADS_UP
        } else {
            style
        }
        notifications.show(event.id, shown, s.alerts, content(event, kind, s), alert = sound)
    }

    private suspend fun content(event: ReminderEvent, kind: AlarmKind, s: UserSettings): ReminderContent {
        val (total, goal) = today()
        val zone = clock.zone
        val date = event.firedAt.atZone(zone).toLocalDate()
        val todaysEvents = events.observeEvents(com.vipuljha.brim.model.DateRange(date, date)).first()
        val occurrence = ReminderPlanner.occurrenceContaining(s.schedule, event.firedAt, zone)
        val elapsed = occurrence?.let {
            Duration.between(it.start, event.firedAt).toMinutes().toFloat() /
                Duration.between(it.start, it.end).toMinutes().coerceAtLeast(1)
        } ?: 0.5f
        val next = ReminderPlanner.nextRegular(s.schedule, s.pause, event.firedAt, zone, event.firedAt, null, null)
        val lastOfDay = occurrence != null && (next == null || next > occurrence.end)
        val context = ReminderEngine.messageContext(
            kind = kind,
            totalMl = total,
            goalMl = goal,
            glassMl = s.glassSize.ml,
            firstToday = todaysEvents.count { it.id != event.id } == 0,
            missedToday = todaysEvents.count { it.outcome == ReminderOutcome.MISSED },
            lastOfDay = lastOfDay,
            dayElapsed = elapsed
        )
        return ReminderContent(
            title = title(context, event, s, goal - total),
            body = this.context.getString(R.string.notif_body, volume(total, s), volume(goal, s)),
            drankLabel = this.context.getString(R.string.notif_drank, volume(s.glassSize.ml, s)),
            laterLabel = this.context.getString(
                R.string.notif_later,
                this.context.getString(R.string.duration_min, s.alerts.defaultSnooze.toMinutes().toInt())
            ),
            intakeMl = total,
            goalMl = goal
        )
    }

    private fun title(messageContext: MessageContext, event: ReminderEvent, s: UserSettings, remainingMl: Int): String {
        val array = when (messageContext) {
            MessageContext.First -> R.array.copy_first
            MessageContext.General -> R.array.copy_general
            MessageContext.OnTrack -> R.array.copy_on_track
            MessageContext.Behind -> R.array.copy_behind
            MessageContext.NearGoal -> R.array.copy_near_goal
            MessageContext.Snoozed -> R.array.copy_snoozed
            MessageContext.Last -> R.array.copy_last
            MessageContext.Nag -> R.array.copy_nag
            MessageContext.MissedSeveral -> R.array.copy_missed
            MessageContext.GoalDone -> R.array.copy_goal_done
        }
        val titles = context.resources.getStringArray(array)
        // Rotate through the group so the same title doesn't repeat back to back.
        val raw = titles[((event.id + event.nagRound + event.snoozeCount) % titles.size).toInt()]
        val amount = if (messageContext == MessageContext.NearGoal) remainingMl.coerceAtLeast(0) else s.glassSize.ml
        return if (raw.contains("%1\$s")) String.format(raw, volume(amount, s)) else raw
    }

    private suspend fun today(): Pair<Int, Int> {
        val today = clock.instant().atZone(clock.zone).toLocalDate()
        return intake.observeTotal(today).first().ml to goals.goalFor(today).ml
    }

    private fun volume(ml: Int, s: UserSettings): String {
        val ounces = s.unit == VolumeUnit.FL_OZ
        val unit = context.getString(if (ounces) R.string.unit_fl_oz else R.string.unit_ml)
        return context.getString(R.string.volume_format, formatAmount(ml, ounces, locale()), unit)
    }

    private fun time(instant: Instant): String = formatTime(
        instant.atZone(clock.zone).toLocalTime(),
        android.text.format.DateFormat.is24HourFormat(context),
        locale()
    )

    private fun locale(): Locale = context.resources.configuration.locales[0]

    private companion object {
        const val MAX_STEPS = 4
        val TOLERANCE: Duration = Duration.ofSeconds(30)
        const val REPOST_DELAY = 2_000L
    }
}
