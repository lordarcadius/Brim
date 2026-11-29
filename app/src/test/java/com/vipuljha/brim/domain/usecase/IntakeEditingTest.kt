package com.vipuljha.brim.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.FakeClock
import com.vipuljha.brim.testing.FakeIntakeRepository
import com.vipuljha.brim.testing.FakeReminderEventRepository
import com.vipuljha.brim.testing.FakeReminderScheduler
import com.vipuljha.brim.testing.TEST_ZONE
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.intakeEntry
import com.vipuljha.brim.testing.reminderEvent
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Test

class IntakeEditingTest {
    private val clock = FakeClock(at(day(11, 29), 13))
    private val intake = FakeIntakeRepository()
    private val events = FakeReminderEventRepository()
    private val scheduler = FakeReminderScheduler()

    private val undoLog = UndoLog(intake, scheduler)
    private val deleteIntake = DeleteIntake(intake, scheduler)
    private val restoreIntake = RestoreIntake(intake, events, scheduler)
    private val editIntake = EditIntake(intake, scheduler, clock)

    @Test
    fun undoLog_removesTheDrinkAndReschedules() = runTest {
        val id = intake.add(intakeEntry())

        assertThat(undoLog(id)).isTrue()

        assertThat(intake.entries.value).isEmpty()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun undoLog_ofAnUnknownDrink_changesNothing() = runTest {
        assertThat(undoLog(42)).isFalse()

        assertThat(scheduler.rescheduleCount).isEqualTo(0)
    }

    @Test
    fun deleteIntake_returnsTheDeletedDrinkForUndo() = runTest {
        val id = intake.add(intakeEntry(ml = 420))

        val deleted = deleteIntake(id)

        assertThat(deleted!!.amount).isEqualTo(Volume(420))
        assertThat(intake.get(id)).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
        assertThat(deleteIntake(id)).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun restoreIntake_putsBackTheSameDrink() = runTest {
        val eventId = events.add(reminderEvent())
        val id = intake.add(intakeEntry(source = IntakeSource.REMINDER, reminderEventId = eventId))
        val deleted = deleteIntake(id)!!

        restoreIntake(deleted)

        assertThat(intake.get(id)).isEqualTo(deleted)
        assertThat(scheduler.rescheduleCount).isEqualTo(2)
    }

    @Test
    fun restoreIntake_dropsALinkToAReminderThatIsGone() = runTest {
        val deleted = intakeEntry(id = 7, reminderEventId = 99)

        restoreIntake(deleted)

        assertThat(intake.get(7)!!.reminderEventId).isNull()
    }

    @Test
    fun editIntake_changesAmountAndTime_andKeepsTheReminderLink() = runTest {
        val eventId = events.add(reminderEvent())
        val id = intake.add(intakeEntry(ml = 250, source = IntakeSource.REMINDER, reminderEventId = eventId))

        editIntake(id, Volume(330), at(day(11, 29), 9, 15))

        val edited = intake.get(id)!!
        assertThat(edited.amount).isEqualTo(Volume(330))
        assertThat(edited.timestamp).isEqualTo(at(day(11, 29), 9, 15))
        assertThat(edited.reminderEventId).isEqualTo(eventId)
        assertThat(edited.source).isEqualTo(IntakeSource.REMINDER)
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun editIntake_toAnotherDayAndTime_usesTheCurrentZone() = runTest {
        val id = intake.add(intakeEntry(timestamp = at(day(11, 29), 9), zone = ZoneId.of("Asia/Kolkata")))

        editIntake(id, Volume(250), day(11, 28), LocalTime.of(21, 15))

        val edited = intake.get(id)!!
        assertThat(edited.localDate).isEqualTo(day(11, 28))
        assertThat(edited.localMinuteOfDay).isEqualTo(21 * 60 + 15)
        assertThat(edited.zone).isEqualTo(TEST_ZONE)
    }

    @Test
    fun editIntake_ofTheAmountOnly_keepsTheOriginalZone() = runTest {
        val kolkata = ZoneId.of("Asia/Kolkata")
        val entry = intakeEntry(timestamp = at(day(11, 29), 9, zone = kolkata), zone = kolkata)
        val id = intake.add(entry)

        editIntake(id, Volume(500), entry.timestamp)

        assertThat(intake.get(id)!!.zone).isEqualTo(kolkata)
    }

    @Test
    fun editIntake_rejectsTheFutureAndEmptyAmounts() = runTest {
        val id = intake.add(intakeEntry())

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { editIntake(id, Volume(250), clock.instant().plusSeconds(60)) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { editIntake(id, Volume(0), clock.instant()) }
        }
        assertThat(scheduler.rescheduleCount).isEqualTo(0)
    }

    @Test
    fun editIntake_ofAnUnknownDrink_returnsFalse() = runTest {
        assertThat(editIntake(5, Volume(250), clock.instant())).isFalse()
    }
}
