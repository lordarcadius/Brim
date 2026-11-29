package com.vipuljha.brim.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.domain.UserDataRepository
import com.vipuljha.brim.model.BackupImportResult
import com.vipuljha.brim.model.BackupProblem
import com.vipuljha.brim.testing.FakeReminderScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BackupUseCasesTest {
    private class FakeUserData : UserDataRepository {
        var erased = false
        var result: BackupImportResult = BackupImportResult.Restored(1, 2, 3)

        override suspend fun exportBackup() = "{\"format\":\"brim-backup\"}"

        override suspend fun importBackup(json: String) = result

        override suspend fun eraseAll() {
            erased = true
        }
    }

    private val data = FakeUserData()
    private val scheduler = FakeReminderScheduler()

    @Test
    fun export_returnsTheBackupDocument() = runTest {
        assertThat(ExportBackup(data)()).contains("brim-backup")
    }

    @Test
    fun restore_reschedulesAfterReplacingTheData() = runTest {
        assertThat(RestoreBackup(data, scheduler)("{}")).isEqualTo(BackupImportResult.Restored(1, 2, 3))

        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun aRejectedRestore_changesNothing() = runTest {
        data.result = BackupImportResult.Rejected(BackupProblem.NOT_A_BRIM_BACKUP)

        RestoreBackup(data, scheduler)("{}")

        assertThat(scheduler.rescheduleCount).isEqualTo(0)
    }

    @Test
    fun erase_wipesEverythingAndReschedules() = runTest {
        EraseAllData(data, scheduler)()

        assertThat(data.erased).isTrue()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }
}
