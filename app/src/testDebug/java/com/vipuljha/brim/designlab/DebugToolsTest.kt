package com.vipuljha.brim.designlab

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.domain.usecase.RespondToReminder
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.reminders.AlarmScheduler
import com.vipuljha.brim.reminders.ReminderCoordinator
import com.vipuljha.brim.reminders.ReminderNotifications
import com.vipuljha.brim.testing.TestGraph
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DebugToolsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val graph = TestGraph()
    private val scheduler =
        AlarmScheduler(app, graph.settings, graph.events, graph.intake, graph.clock, ReminderNotifications(app))
    private val shift = DebugClockShift(app)
    private val tools = DebugTools(
        coordinator = ReminderCoordinator(
            app,
            graph.settings,
            graph.events,
            graph.intake,
            graph.goals,
            RespondToReminder(graph.events, graph.intake, graph.settings, graph.transactions, scheduler, graph.clock),
            ReminderNotifications(app),
            scheduler,
            graph.device,
            graph.clock
        ),
        updateSettings = graph.updateSettings,
        settingsRepository = graph.settings,
        shift = shift,
        scheduler = scheduler,
        intake = graph.intake,
        events = graph.events,
        goals = graph.goals,
        transactions = graph.transactions,
        clock = graph.clock
    )
    private val today = graph.clock.instant().atZone(graph.clock.zone).toLocalDate()

    @Test
    fun seedingMovesTheFirstGoalBack_insteadOfAddingAnother() = runTest {
        graph.goals.save(GoalChange(effectiveFrom = today, goal = Volume(2500), changedAt = graph.clock.instant()))

        val added = tools.seed()

        assertThat(added).isNotNull()
        val changes = graph.goals.observeChanges().first()
        assertThat(changes.map { it.effectiveFrom to it.goal }).containsExactly(today.minusDays(90) to Volume(2500))
    }

    @Test
    fun seedingTwiceDoesNothing() = runTest {
        tools.seed()
        val count = graph.intake.entries.value.size

        assertThat(tools.seed()).isNull()
        assertThat(graph.intake.entries.value).hasSize(count)
    }

    @Test
    fun theClockShiftIsKeptAndCanBeReset() = runTest {
        tools.shiftClock(Duration.ofHours(1))
        tools.shiftClock(Duration.ofDays(1))
        assertThat(DebugClockShift(app).offset()).isEqualTo(Duration.ofHours(25))

        tools.shiftClock(null)
        assertThat(DebugClockShift(app).offset()).isEqualTo(Duration.ZERO)
    }

    @Test
    fun everyMinuteSwitchesTheIntervalAndBack() = runTest {
        tools.setEveryMinute(true)
        assertThat(graph.settings.current.value.schedule.interval).isEqualTo(Duration.ofMinutes(1))

        tools.setEveryMinute(false)
        assertThat(graph.settings.current.value.schedule.interval).isEqualTo(Duration.ofMinutes(60))
    }
}
