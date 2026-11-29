package com.vipuljha.brim.data.database

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [IntakeEntryEntity::class, ReminderEventEntity::class, GoalChangeEntity::class],
    version = 1,
    exportSchema = true
)
abstract class BrimDatabase : RoomDatabase() {
    abstract fun intakeDao(): IntakeDao

    abstract fun reminderEventDao(): ReminderEventDao

    abstract fun goalChangeDao(): GoalChangeDao

    companion object {
        const val NAME = "brim.db"
    }
}
