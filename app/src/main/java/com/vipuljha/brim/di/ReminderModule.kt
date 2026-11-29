package com.vipuljha.brim.di

import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.reminders.ReminderResponder
import com.vipuljha.brim.reminders.AlarmScheduler
import com.vipuljha.brim.reminders.AndroidDeviceStatusSource
import com.vipuljha.brim.reminders.ReminderCoordinator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {
    @Binds
    abstract fun deviceStatus(source: AndroidDeviceStatusSource): DeviceStatusSource

    @Binds
    abstract fun reminderScheduler(scheduler: AlarmScheduler): ReminderScheduler

    @Binds
    abstract fun reminderResponder(coordinator: ReminderCoordinator): ReminderResponder
}
