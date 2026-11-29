package com.vipuljha.brim.domain.usecase

import com.vipuljha.brim.domain.ReminderScheduler
import com.vipuljha.brim.domain.UserDataRepository
import com.vipuljha.brim.model.BackupImportResult
import javax.inject.Inject

class ExportBackup @Inject constructor(private val data: UserDataRepository) {
    suspend operator fun invoke(): String = data.exportBackup()
}

class RestoreBackup @Inject constructor(
    private val data: UserDataRepository,
    private val scheduler: ReminderScheduler
) {
    suspend operator fun invoke(json: String): BackupImportResult = data.importBackup(json).also { result ->
        if (result is BackupImportResult.Restored) scheduler.reschedule()
    }
}

class EraseAllData @Inject constructor(private val data: UserDataRepository, private val scheduler: ReminderScheduler) {
    suspend operator fun invoke() {
        data.eraseAll()
        scheduler.reschedule()
    }
}
