package com.vipuljha.brim.domain.usecase

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.ThemeMode
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.testing.FakeClock
import com.vipuljha.brim.testing.FakeReminderEventRepository
import com.vipuljha.brim.testing.FakeReminderScheduler
import com.vipuljha.brim.testing.FakeSettingsRepository
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.reminderEvent
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UpdateSettingsTest {
    private val clock = FakeClock(at(day(11, 29), 13))
    private val settings = FakeSettingsRepository()
    private val events = FakeReminderEventRepository()
    private val scheduler = FakeReminderScheduler()
    private val updateSettings = UpdateSettings(settings, events, scheduler, clock)

    @Test
    fun changingTheInterval_restartsTheCountdownAndReschedules() = runTest {
        val updated = updateSettings { it.copy(schedule = it.schedule.copy(interval = Duration.ofMinutes(90))) }

        assertThat(updated.schedule.interval).isEqualTo(Duration.ofMinutes(90))
        assertThat(updated.scheduleChangedAt).isEqualTo(clock.instant())
        assertThat(settings.current.value).isEqualTo(updated)
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun changingTheAlertStyle_reschedulesWithoutRestartingTheCountdown() = runTest {
        val updated = updateSettings { it.copy(alerts = it.alerts.copy(style = AlertStyle.ALARM)) }

        assertThat(updated.scheduleChangedAt).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun turningOffResetOnDrink_reschedulesWithoutRestartingTheCountdown() = runTest {
        val updated = updateSettings { it.copy(schedule = it.schedule.copy(resetOnDrink = false)) }

        assertThat(updated.scheduleChangedAt).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun changingTheTheme_touchesNothingElse() = runTest {
        val updated = updateSettings { it.copy(theme = ThemeMode.DARK) }

        assertThat(updated.theme).isEqualTo(ThemeMode.DARK)
        assertThat(updated.scheduleChangedAt).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(0)
    }

    @Test
    fun pausing_skipsTheOpenReminder() = runTest {
        val eventId = events.add(reminderEvent(firedAt = at(day(11, 29), 12, 55)))

        val updated = updateSettings { it.copy(pause = PauseState.Until(clock.instant().plus(Duration.ofHours(1)))) }

        assertThat(events.get(eventId)!!.outcome).isEqualTo(ReminderOutcome.SKIPPED)
        assertThat(events.get(eventId)!!.respondedAt).isNull()
        assertThat(updated.scheduleChangedAt).isNull()
        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }

    @Test
    fun resuming_restartsTheCountdown() = runTest {
        settings.current.value = UserSettings(pause = PauseState.Indefinitely)

        val updated = updateSettings { it.copy(pause = PauseState.None) }

        assertThat(updated.scheduleChangedAt).isEqualTo(clock.instant())
    }

    @Test
    fun switchingRemindersOff_skipsTheOpenReminder() = runTest {
        val eventId = events.add(
            reminderEvent(
                firedAt = at(day(11, 29), 12, 40),
                outcome = ReminderOutcome.SNOOZED,
                snoozedUntil = at(day(11, 29), 13, 5)
            )
        )

        val updated = updateSettings { it.copy(schedule = it.schedule.copy(enabled = false)) }

        assertThat(events.get(eventId)!!.outcome).isEqualTo(ReminderOutcome.SKIPPED)
        assertThat(events.get(eventId)!!.snoozedUntil).isNull()
        assertThat(updated.scheduleChangedAt).isEqualTo(clock.instant())
    }

    @Test
    fun observeSettings_followsChanges() = runTest {
        ObserveSettings(settings)().test {
            assertThat(awaitItem().theme).isEqualTo(ThemeMode.SYSTEM)
            updateSettings { it.copy(theme = ThemeMode.LIGHT) }
            assertThat(awaitItem().theme).isEqualTo(ThemeMode.LIGHT)
        }
    }

    @Test
    fun finishingOnboardingSchedulesEvenWhenTheChoicesMatchTheDefaults() = runTest {
        settings.current.value = UserSettings(onboardingCompleted = false)

        updateSettings { it.copy(onboardingCompleted = true) }

        assertThat(scheduler.rescheduleCount).isEqualTo(1)
    }
}
