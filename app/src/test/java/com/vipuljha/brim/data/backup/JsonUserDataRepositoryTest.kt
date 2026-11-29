package com.vipuljha.brim.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.data.repository.RoomGoalRepository
import com.vipuljha.brim.data.repository.RoomIntakeRepository
import com.vipuljha.brim.data.repository.RoomReminderEventRepository
import com.vipuljha.brim.model.BackupImportResult
import com.vipuljha.brim.model.BackupProblem
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.FakeClock
import com.vipuljha.brim.testing.FakeSettingsRepository
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.goalChange
import com.vipuljha.brim.testing.inMemoryDatabase
import com.vipuljha.brim.testing.intakeEntry
import com.vipuljha.brim.testing.reminderEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JsonUserDataRepositoryTest {
    private val db = inMemoryDatabase()
    private val intake = RoomIntakeRepository(db.intakeDao())
    private val events = RoomReminderEventRepository(db.reminderEventDao())
    private val goals = RoomGoalRepository(db.goalChangeDao())
    private val settings = FakeSettingsRepository(UserSettings(onboardingCompleted = true, glassSize = Volume(330)))
    private val data = JsonUserDataRepository(db, settings, FakeClock())

    @After
    fun close() = db.close()

    private suspend fun seed() {
        val eventId = events.add(reminderEvent(firedAt = at(day(11, 29), 10), outcome = ReminderOutcome.DRANK))
        intake.add(intakeEntry(ml = 250, timestamp = at(day(11, 28), 9)))
        intake.add(intakeEntry(ml = 330, source = IntakeSource.REMINDER, reminderEventId = eventId))
        goals.save(goalChange(day(11, 1), 2200))
    }

    private suspend fun snapshot() = listOf(
        db.intakeDao().getAll(),
        db.reminderEventDao().getAll(),
        db.goalChangeDao().getAll()
    )

    @Test
    fun exportThenImport_restoresEverythingExactly() = runTest {
        seed()
        val before = snapshot()
        val backup = data.exportBackup()

        data.eraseAll()
        assertThat(snapshot().flatten()).isEmpty()
        assertThat(settings.current.value).isEqualTo(UserSettings())

        val result = data.importBackup(backup)

        val restored = BackupImportResult.Restored(intakeEntries = 2, reminderEvents = 1, goalChanges = 1)
        assertThat(result).isEqualTo(restored)
        assertThat(snapshot()).isEqualTo(before)
        assertThat(settings.current.value.glassSize).isEqualTo(Volume(330))
        assertThat(settings.current.value.onboardingCompleted).isTrue()
    }

    @Test
    fun import_replacesWhatIsOnThePhone() = runTest {
        val backup = data.exportBackup()
        seed()

        data.importBackup(backup)

        assertThat(snapshot().flatten()).isEmpty()
    }

    @Test
    fun aRejectedImport_changesNothing() = runTest {
        seed()
        val before = snapshot()

        val result = data.importBackup("""{"some":"other app"}""")

        assertThat(result).isEqualTo(BackupImportResult.Rejected(BackupProblem.NOT_A_BRIM_BACKUP))
        assertThat(snapshot()).isEqualTo(before)
        assertThat(settings.current.value.glassSize).isEqualTo(Volume(330))
    }

    @Test
    fun eraseAll_clearsEveryTableAndResetsSettings() = runTest {
        seed()

        data.eraseAll()

        assertThat(snapshot().flatten()).isEmpty()
        assertThat(settings.current.value).isEqualTo(UserSettings())
        assertThat(intake.observeAllEntries().first()).isEmpty()
    }
}
