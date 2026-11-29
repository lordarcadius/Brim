package com.vipuljha.brim.reminders

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.model.DeviceStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class AndroidDeviceStatusSource @Inject constructor(@param:ApplicationContext private val context: Context) :
    DeviceStatusSource {
    private val state = MutableStateFlow(read())
    override val status: StateFlow<DeviceStatus> = state.asStateFlow()

    override fun refresh() {
        state.value = read()
    }

    private fun read(): DeviceStatus {
        val notifications = NotificationManagerCompat.from(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val alarms = context.getSystemService(AlarmManager::class.java)
        val activity = context.getSystemService(ActivityManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        val channelsOn = manager?.notificationChannels.orEmpty()
            .filter { it.id.startsWith(ReminderChannels.PREFIX) }
            .none { it.importance == NotificationManager.IMPORTANCE_NONE }
        return DeviceStatus(
            notificationsAllowed = notifications.areNotificationsEnabled(),
            reminderChannelsOn = channelsOn,
            exactAlarmsAllowed = alarms?.canScheduleExactAlarms() ?: false,
            backgroundRestricted = activity?.isBackgroundRestricted ?: false,
            batteryUnrestricted = power?.isIgnoringBatteryOptimizations(context.packageName) ?: false,
            fullScreenAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                manager?.canUseFullScreenIntent() ?: false
            } else {
                true
            },
            manufacturer = Build.MANUFACTURER.orEmpty()
        )
    }
}

/** Notification channel ids (PLAN §5.6). Created in Phase 3; listed here so status checks find them. */
object ReminderChannels {
    const val PREFIX = "reminder_"
}
