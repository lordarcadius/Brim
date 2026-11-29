package com.vipuljha.brim.di

import com.vipuljha.brim.domain.ReminderScheduler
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
object ReminderModule {
    @Provides
    fun reminderScheduler(): ReminderScheduler = NoOpReminderScheduler
}
