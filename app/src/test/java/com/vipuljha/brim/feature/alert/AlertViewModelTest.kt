package com.vipuljha.brim.feature.alert

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.domain.reminders.ReminderAction
import com.vipuljha.brim.domain.reminders.ReminderResponder
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.testing.MainDispatcherRule
import com.vipuljha.brim.testing.TestGraph
import com.vipuljha.brim.testing.reminderEvent
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class AlertViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val graph = TestGraph()
    private val answers = mutableListOf<Pair<ReminderAction, Long>>()
    private val responder = object : ReminderResponder {
        override suspend fun respond(action: ReminderAction, eventId: Long, snoozeMinutes: Int?) {
            answers += action to eventId
        }
    }
    private val viewModel by lazy {
        AlertViewModel(graph.events, graph.intake, graph.goals, graph.settings, responder, graph.clock)
    }

    @Test
    fun theScreenClosesWhenItsReminderIsClosedElsewhere() = runTest {
        graph.events.events.value = listOf(reminderEvent(id = 4, firedAt = graph.clock.instant()))
        viewModel.load(4)
        advanceUntilIdle()

        viewModel.closes.test {
            graph.events.events.value = graph.events.events.value.map { it.copy(outcome = ReminderOutcome.MISSED) }
            awaitItem()
        }
    }

    @Test
    fun aNewReminderReplacesTheOneOnScreen() = runTest {
        val now = graph.clock.instant()
        graph.events.events.value = listOf(
            reminderEvent(id = 4, firedAt = now.minusSeconds(3600), outcome = ReminderOutcome.MISSED),
            reminderEvent(id = 5, firedAt = now)
        )
        viewModel.load(4)
        advanceUntilIdle()
        viewModel.load(5)
        advanceUntilIdle()

        viewModel.onIntent(AlertIntent.Drank)
        advanceUntilIdle()

        assertThat(answers).containsExactly(ReminderAction.DRANK to 5L)
    }
}
