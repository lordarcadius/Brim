package com.vipuljha.brim.di

import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.reminders.AndroidDeviceStatusSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Stands in until the AlarmManager scheduler exists (Phase 3). */
object NoOpReminderScheduler : ReminderScheduler {
    override suspend fun reschedule() = Unit
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {
    @Binds
    abstract fun deviceStatus(source: AndroidDeviceStatusSource): DeviceStatusSource

    companion object {
        @Provides
        fun reminderScheduler(): ReminderScheduler = NoOpReminderScheduler
    }
}
