package com.vipuljha.brim.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStoreFile
import androidx.room3.Room
import com.vipuljha.brim.data.ClockShift
import com.vipuljha.brim.data.DeviceClock
import com.vipuljha.brim.data.backup.JsonUserDataRepository
import com.vipuljha.brim.data.database.BrimDatabase
import com.vipuljha.brim.data.database.GoalChangeDao
import com.vipuljha.brim.data.database.IntakeDao
import com.vipuljha.brim.data.database.ReminderEventDao
import com.vipuljha.brim.data.datastore.DataStoreSettingsRepository
import com.vipuljha.brim.data.datastore.createSettingsDataStore
import com.vipuljha.brim.data.repository.RoomGoalRepository
import com.vipuljha.brim.data.repository.RoomIntakeRepository
import com.vipuljha.brim.data.repository.RoomReminderEventRepository
import com.vipuljha.brim.data.repository.RoomTransactionRunner
import com.vipuljha.brim.domain.ClockCurrentDay
import com.vipuljha.brim.domain.CurrentDay
import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.domain.IntakeRepository
import com.vipuljha.brim.domain.ReminderEventRepository
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.TransactionRunner
import com.vipuljha.brim.domain.UserDataRepository
import com.vipuljha.brim.model.UserSettings
import dagger.Binds
import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.util.Optional
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): BrimDatabase =
        Room.databaseBuilder(context, BrimDatabase::class.java, BrimDatabase.NAME).build()

    @Provides
    fun intakeDao(db: BrimDatabase): IntakeDao = db.intakeDao()

    @Provides
    fun reminderEventDao(db: BrimDatabase): ReminderEventDao = db.reminderEventDao()

    @Provides
    fun goalChangeDao(db: BrimDatabase): GoalChangeDao = db.goalChangeDao()

    @Provides
    @Singleton
    fun settingsDataStore(
        @ApplicationContext context: Context,
        @IoDispatcher io: CoroutineDispatcher
    ): DataStore<UserSettings> =
        createSettingsDataStore(CoroutineScope(io + SupervisorJob())) { context.dataStoreFile("settings.json") }

    @Provides
    @Singleton
    fun clock(shift: Optional<ClockShift>): Clock = DeviceClock(shift.orElse(null))
}

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {
    @Binds
    fun intakeRepository(impl: RoomIntakeRepository): IntakeRepository

    @Binds
    fun reminderEventRepository(impl: RoomReminderEventRepository): ReminderEventRepository

    @Binds
    fun goalRepository(impl: RoomGoalRepository): GoalRepository

    @Binds
    fun settingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    fun userDataRepository(impl: JsonUserDataRepository): UserDataRepository

    @Binds
    fun transactionRunner(impl: RoomTransactionRunner): TransactionRunner

    @Binds
    fun currentDay(impl: ClockCurrentDay): CurrentDay

    @BindsOptionalOf
    fun clockShift(): ClockShift
}
