package com.vipuljha.brim.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.vipuljha.brim.MainActivity
import com.vipuljha.brim.data.toSystemTime
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.reminders.AlarmPlan
import com.vipuljha.brim.domain.reminders.ReminderEngine
import com.vipuljha.brim.model.ReminderOutcome
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Keeps exactly one alarm registered: the earliest thing reminders need next (PLAN §5.6).
 * Every write in the app calls [reschedule], so the alarm always matches the stored state.
 */
@Singleton
class AlarmScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val events: ReminderEventRepository,
    private val intake: IntakeRepository,
    private val clock: Clock,
    private val notifications: ReminderNotifications
) : ReminderScheduler {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    override suspend fun reschedule() {
        // Whatever closed the reminder (a drink logged in the app, pausing, erasing), its
        // notification goes too, and with it any alarm sound still looping.
        if (events.openEvent()?.outcome != ReminderOutcome.PENDING) notifications.cancel()
        val plan = currentPlan()
        val pending = alarmIntent(plan)
        if (plan == null) {
            alarms?.cancel(pending)
            return
        }
        set(plan, pending)
    }

    /** The next thing reminders need. With [due], a regular reminder whose time has come counts as now. */
    suspend fun currentPlan(due: Boolean = false): AlarmPlan? {
        val s = settings.settings.first()
        if (!s.onboardingCompleted) return null
        return ReminderEngine.plan(
            settings = s,
            now = clock.instant(),
            zone = clock.zone,
            open = events.openEvent(),
            lastFiredAt = events.latest()?.firedAt,
            lastDrinkAt = intake.latest()?.timestamp,
            due = due
        )
    }

    private fun set(plan: AlarmPlan, pending: PendingIntent) {
        val manager = alarms ?: return
        val at = clock.toSystemTime(plan.at).toEpochMilli()
        when {
            plan.alarmClock && manager.canScheduleExactAlarms() -> {
                val show = PendingIntent.getActivity(
                    context,
                    2,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pending)
            }

            manager.canScheduleExactAlarms() -> manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)

            // Without exact alarms Android may deliver a little late; a short window keeps it close.
            else -> manager.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW_MILLIS, pending)
        }
    }

    private fun alarmIntent(plan: AlarmPlan?): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).setAction(ReminderAlarmReceiver.ACTION_ALARM)
        if (plan != null) {
            intent.putExtra(ReminderAlarmReceiver.EXTRA_KIND, plan.kind.name).putExtra(
                ReminderAlarmReceiver.EXTRA_EVENT_ID,
                plan.eventId ?: -1L
            )
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private companion object {
        const val REQUEST_CODE = 42
        const val WINDOW_MILLIS = 5 * 60_000L
    }
}
