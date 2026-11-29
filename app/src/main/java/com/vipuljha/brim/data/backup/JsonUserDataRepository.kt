package com.vipuljha.brim.data.backup

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import com.vipuljha.brim.data.database.BrimDatabase
import com.vipuljha.brim.data.repository.toEntity
import com.vipuljha.brim.data.repository.toModel
import com.vipuljha.brim.domain.SettingsRepository
import com.vipuljha.brim.domain.UserDataRepository
import com.vipuljha.brim.model.BackupImportResult
import com.vipuljha.brim.model.UserSettings
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class JsonUserDataRepository @Inject constructor(
    private val db: BrimDatabase,
    private val settings: SettingsRepository,
    private val clock: Clock
) : UserDataRepository {
    override suspend fun exportBackup(): String {
        val currentSettings = settings.settings.first()
        val contents = db.withReadTransaction {
            BackupContents(
                intakeEntries = db.intakeDao().getAll().map { it.toModel() },
                reminderEvents = db.reminderEventDao().getAll().map { it.toModel() },
                goalChanges = db.goalChangeDao().getAll().map { it.toModel() },
                settings = currentSettings
            )
        }
        return BackupCodec.encode(contents, clock.instant())
    }

    override suspend fun importBackup(json: String): BackupImportResult {
        val contents = when (val decoded = BackupCodec.decode(json)) {
            is BackupDecodeResult.Invalid -> return BackupImportResult.Rejected(decoded.problem)
            is BackupDecodeResult.Valid -> decoded.contents
        }
        db.withWriteTransaction {
            clearTables()
            db.reminderEventDao().insertAll(contents.reminderEvents.map { it.toEntity() })
            db.intakeDao().insertAll(contents.intakeEntries.map { it.toEntity() })
            db.goalChangeDao().insertAll(contents.goalChanges.map { it.toEntity() })
        }
        settings.update { contents.settings }
        return BackupImportResult.Restored(
            intakeEntries = contents.intakeEntries.size,
            reminderEvents = contents.reminderEvents.size,
            goalChanges = contents.goalChanges.size
        )
    }

    override suspend fun eraseAll() {
        db.withWriteTransaction { clearTables() }
        settings.update { UserSettings() }
    }

    private suspend fun clearTables() {
        db.intakeDao().deleteAll()
        db.reminderEventDao().deleteAll()
        db.goalChangeDao().deleteAll()
    }
}
