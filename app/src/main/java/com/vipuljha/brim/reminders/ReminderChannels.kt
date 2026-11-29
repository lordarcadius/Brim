package com.vipuljha.brim.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.net.toUri
import com.vipuljha.brim.R
import com.vipuljha.brim.model.AlertSettings
import com.vipuljha.brim.model.AlertStyle

/** Notification channels (PLAN §5.6). The alarm channel's id carries its sound, because a channel's sound can't change. */
object ReminderChannels {
    const val PREFIX = "reminder_"
    const val HEADS_UP = "reminder_heads_up"
    const val STICKY = "reminder_sticky"
    const val STICKY_HEADS_UP = "reminder_sticky_heads_up"
    const val FULL_SCREEN = "reminder_full_screen"
    private const val ALARM_PREFIX = "reminder_alarm_"
    const val STATUS = "brim_status"

    private val ALARM_VIBRATION = longArrayOf(0, 600, 400, 600, 400)

    fun alarmChannelId(alerts: AlertSettings): String =
        ALARM_PREFIX + "${alerts.alarmSoundUri}|${alerts.vibrate}".hashCode().toUInt().toString(16)

    fun forStyle(style: AlertStyle, alerts: AlertSettings): String = when (style) {
        AlertStyle.HEADS_UP -> HEADS_UP
        AlertStyle.STICKY -> STICKY
        AlertStyle.STICKY_HEADS_UP -> STICKY_HEADS_UP
        AlertStyle.FULL_SCREEN -> FULL_SCREEN
        AlertStyle.ALARM -> alarmChannelId(alerts)
    }

    /** Creates every channel (cheap when they exist) and swaps the alarm channel when its sound changes. */
    fun ensure(context: Context, alerts: AlertSettings) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        fun channel(id: String, name: Int, body: Int, importance: Int) =
            NotificationChannel(id, context.getString(name), importance).apply { description = context.getString(body) }

        val alarmId = alarmChannelId(alerts)
        val alarm = channel(
            alarmId,
            R.string.channel_alarm,
            R.string.channel_alarm_body,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            val sound = alerts.alarmSoundUri?.toUri() ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            setSound(
                sound,
                AudioAttributes.Builder().setUsage(
                    AudioAttributes.USAGE_ALARM
                ).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            )
            enableVibration(alerts.vibrate)
            if (alerts.vibrate) vibrationPattern = ALARM_VIBRATION
            setBypassDnd(false)
        }
        manager.createNotificationChannels(
            listOf(
                channel(
                    HEADS_UP,
                    R.string.channel_heads_up,
                    R.string.channel_heads_up_body,
                    NotificationManager.IMPORTANCE_HIGH
                ),
                channel(
                    STICKY,
                    R.string.channel_sticky,
                    R.string.channel_sticky_body,
                    NotificationManager.IMPORTANCE_DEFAULT
                ),
                channel(
                    STICKY_HEADS_UP,
                    R.string.channel_sticky_heads_up,
                    R.string.channel_sticky_heads_up_body,
                    NotificationManager.IMPORTANCE_HIGH
                ),
                channel(
                    FULL_SCREEN,
                    R.string.channel_full_screen,
                    R.string.channel_full_screen_body,
                    NotificationManager.IMPORTANCE_HIGH
                ),
                alarm,
                channel(
                    STATUS,
                    R.string.channel_status,
                    R.string.channel_status_body,
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        )
        manager.notificationChannels
            .filter { it.id.startsWith(ALARM_PREFIX) && it.id != alarmId }
            .forEach { manager.deleteNotificationChannel(it.id) }
    }
}
