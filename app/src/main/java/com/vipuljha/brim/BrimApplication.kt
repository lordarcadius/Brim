package com.vipuljha.brim

import android.app.Application
import com.vipuljha.brim.di.ApplicationScope
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.reminders.AlarmScheduler
import com.vipuljha.brim.reminders.ReminderChannels
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltAndroidApp
class BrimApplication : Application() {
    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var scheduler: AlarmScheduler

    @Inject
    @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        // Channels exist before any reminder fires, and the alarm matches the stored state after any start.
        scope.launch {
            ReminderChannels.ensure(this@BrimApplication, settings.settings.first().alerts)
            scheduler.reschedule()
        }
    }
}
