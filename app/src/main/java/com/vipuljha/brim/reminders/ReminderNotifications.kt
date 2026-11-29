package com.vipuljha.brim.reminders

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.vipuljha.brim.MainActivity
import com.vipuljha.brim.R
import com.vipuljha.brim.feature.alert.AlertActivity
import com.vipuljha.brim.model.AlertSettings
import com.vipuljha.brim.model.AlertStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** What a reminder says, already formatted for the user's units. */
data class ReminderContent(
    val title: String,
    val body: String,
    val drankLabel: String,
    val laterLabel: String,
    val intakeMl: Int,
    val goalMl: Int
)

/** Builds and posts reminder notifications for each style (DESIGN.md §9). */
@Singleton
class ReminderNotifications @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun show(eventId: Long, style: AlertStyle, alerts: AlertSettings, content: ReminderContent, alert: Boolean = true) {
        ReminderChannels.ensure(context, alerts)
        val sticky = style == AlertStyle.STICKY || style == AlertStyle.STICKY_HEADS_UP || style == AlertStyle.ALARM
        val builder = NotificationCompat.Builder(context, ReminderChannels.forStyle(style, alerts))
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT)
            .setContentTitle(content.title)
            .setContentText(content.body)
            .setCategory(
                if (style ==
                    AlertStyle.ALARM
                ) {
                    NotificationCompat.CATEGORY_ALARM
                } else {
                    NotificationCompat.CATEGORY_REMINDER
                }
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp())
            .setDeleteIntent(action(ReminderActionReceiver.ACTION_DISMISSED, eventId))
            .addAction(0, content.drankLabel, action(ReminderActionReceiver.ACTION_DRANK, eventId))
            .addAction(0, content.laterLabel, action(ReminderActionReceiver.ACTION_LATER, eventId))
            .setOngoing(sticky)
            .setOnlyAlertOnce(!alert)
            .setSilent(!alert && style != AlertStyle.FULL_SCREEN && style != AlertStyle.ALARM)
            .setAutoCancel(false)
        if (sticky) {
            builder.setSubText(context.getString(R.string.notif_waiting))
            builder.setStyle(progress(content))
        }
        if (style == AlertStyle.FULL_SCREEN || style == AlertStyle.ALARM) {
            builder.setFullScreenIntent(fullScreen(eventId), true)
        }
        val notification = builder.build()
        if (style == AlertStyle.ALARM && alert) notification.flags = notification.flags or Notification.FLAG_INSISTENT
        post(REMINDER_ID, notification)
    }

    /** A short, silent note after Drank or Later that clears itself (PLAN §5.6). */
    fun confirm(title: String, body: String) {
        val notification = NotificationCompat.Builder(context, ReminderChannels.STATUS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(body)
            .setSilent(true)
            .setTimeoutAfter(CONFIRMATION_MILLIS)
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        manager.cancel(REMINDER_ID)
        post(CONFIRMATION_ID, notification)
    }

    fun cancel() = manager.cancel(REMINDER_ID)

    /** Today's intake as an unpromoted progress style on API 36+; older versions get a plain bar (PLAN D-22). */
    private fun progress(content: ReminderContent): NotificationCompat.ProgressStyle {
        val goal = content.goalMl.coerceAtLeast(1)
        return NotificationCompat.ProgressStyle()
            .setProgressSegments(listOf(NotificationCompat.ProgressStyle.Segment(goal).setColor(ACCENT)))
            .setProgress(content.intakeMl.coerceIn(0, goal))
    }

    private fun post(id: Int, notification: Notification) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) manager.notify(id, notification)
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(
            context,
            MainActivity::class.java
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun fullScreen(eventId: Long): PendingIntent = PendingIntent.getActivity(
        context,
        1,
        AlertActivity.intent(context, eventId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun action(action: String, eventId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        action.hashCode(),
        Intent(
            context,
            ReminderActionReceiver::class.java
        ).setAction(action).putExtra(ReminderActionReceiver.EXTRA_EVENT_ID, eventId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    companion object {
        const val REMINDER_ID = 1001
        const val CONFIRMATION_ID = 1002
        private const val CONFIRMATION_MILLIS = 4_000L
        private const val ACCENT = 0xFF1F6AD0.toInt()
    }
}
