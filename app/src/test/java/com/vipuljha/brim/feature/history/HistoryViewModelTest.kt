package com.vipuljha.brim.feature.history

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.MainDispatcherRule
import com.vipuljha.brim.testing.TestGraph
import com.vipuljha.brim.testing.intakeEntry
import com.vipuljha.brim.ui.TimelineItem
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class HistoryViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val graph = TestGraph()
    private val vm by lazy {
        HistoryViewModel(
            graph.observeHistory,
            graph.observeSettings,
            graph.currentDay,
            graph.logIntake,
            graph.editIntake,
            graph.deleteIntake,
            graph.restoreIntake,
            graph.clock
        )
    }

    private fun seed() {
        graph.intake.entries.value = listOf(intakeEntry(ml = 330, id = 1, timestamp = graph.clock.instant()))
    }

    @Test
    fun listsDaysWithDrinks() = runTest {
        seed()

        val day = vm.state.first { it != null && it.days.isNotEmpty() }!!.days.single()

        assertThat(day.totalMl).isEqualTo(330)
        assertThat((day.items.single() as TimelineItem.Drink).ml).isEqualTo(330)
    }

    @Test
    fun emptyWhenNothingLogged() = runTest {
        assertThat(vm.state.first { it != null }!!.days).isEmpty()
    }

    @Test
    fun editingADrinkSavesTheNewAmountAndTime() = runTest {
        seed()
        vm.state.first { it != null && it.days.isNotEmpty() }

        vm.onIntent(HistoryIntent.OpenDrink(1))
        vm.onIntent(HistoryIntent.SetAmount(400))
        vm.setTime(LocalTime.of(9, 15))
        assertThat(vm.state.first { it?.edit?.changed == true }!!.edit!!.amountMl).isEqualTo(400)
        vm.onIntent(HistoryIntent.Save)

        val saved = graph.intake.entries.value.single()
        assertThat(saved.amount).isEqualTo(Volume(400))
        assertThat(saved.timestamp.atZone(graph.clock.zone).toLocalTime()).isEqualTo(LocalTime.of(9, 15))
    }

    @Test
    fun deleteOffersUndoThatPutsTheDrinkBack() = runTest {
        seed()
        vm.state.first { it != null && it.days.isNotEmpty() }

        vm.onIntent(HistoryIntent.Delete(1))
        assertThat(vm.state.first { it?.undoMl != null }!!.undoMl).isEqualTo(330)
        assertThat(graph.intake.entries.value).isEmpty()

        vm.onIntent(HistoryIntent.Undo)
        assertThat(graph.intake.entries.value.single().amount).isEqualTo(Volume(330))
    }

    @Test
    fun theEmptyStateLogsAGlass() = runTest {
        vm.onIntent(HistoryIntent.LogGlass(250))

        assertThat(graph.intake.entries.value.single().amount).isEqualTo(Volume(250))
    }

    @Test
    fun editingADrinkIntoTheFutureSavesItAtNowInsteadOfCrashing() = runTest {
        seed()
        vm.state.first { it != null && it.days.isNotEmpty() }

        vm.onIntent(HistoryIntent.OpenDrink(1))
        vm.setTime(graph.clock.instant().atZone(graph.clock.zone).toLocalTime().plusHours(3))
        vm.onIntent(HistoryIntent.Save)
        advanceUntilIdle()

        assertThat(graph.intake.entries.value.single().timestamp).isAtMost(graph.clock.instant())
    }
}
