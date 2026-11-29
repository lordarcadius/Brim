package com.vipuljha.brim.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vipuljha.brim.di.ApplicationScope
import com.vipuljha.brim.domain.reminders.ReminderAction
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Runs [block] off the main thread and keeps the receiver alive until it finishes (a few seconds at most). */
private fun BroadcastReceiver.work(scope: CoroutineScope, block: suspend () -> Unit) {
    val pending = goAsync()
    scope.launch {
        try {
            withTimeoutOrNull(WORK_LIMIT_MILLIS) { block() }
        } finally {
            pending.finish()
        }
    }
}

/** The single reminder alarm. It re-checks stored state rather than trusting its extras (PLAN §5.6). */
@AndroidEntryPoint
class ReminderAlarmReceiver : BroadcastReceiver() {
    @Inject
    lateinit var coordinator: ReminderCoordinator

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ALARM) return
        work(scope) { coordinator.onAlarm() }
    }

    companion object {
        const val ACTION_ALARM = "com.vipuljha.brim.action.REMINDER_ALARM"
        const val EXTRA_KIND = "kind"
        const val EXTRA_EVENT_ID = "eventId"
    }
}

/** Drank, Later and swipe-away from a notification, handled without opening the app. */
@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {
    @Inject
    lateinit var coordinator: ReminderCoordinator

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L).takeIf { it >= 0 } ?: return
        val action = when (intent.action) {
            ACTION_DRANK -> ReminderAction.DRANK
            ACTION_LATER -> ReminderAction.LATER
            ACTION_DISMISSED -> ReminderAction.DISMISSED
            else -> return
        }
        work(scope) { coordinator.onAction(action, eventId) }
    }

    companion object {
        const val ACTION_DRANK = "com.vipuljha.brim.action.DRANK"
        const val ACTION_LATER = "com.vipuljha.brim.action.LATER"
        const val ACTION_DISMISSED = "com.vipuljha.brim.action.DISMISSED"
        const val EXTRA_EVENT_ID = "eventId"
    }
}

/** Puts the alarm back after a reboot, an app update, or a clock or time-zone change. It never alerts directly. */
@AndroidEntryPoint
class RescheduleReceiver : BroadcastReceiver() {
    @Inject
    lateinit var scheduler: AlarmScheduler

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        work(scope) { scheduler.reschedule() }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
    }
}

/** Android allows a receiver about 10 s; stop a little before. */
private const val WORK_LIMIT_MILLIS = 9_000L
