package com.vipuljha.brim.feature.dashboard

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.testing.MainDispatcherRule
import com.vipuljha.brim.testing.TestGraph
import com.vipuljha.brim.testing.intakeEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class DashboardViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val graph = TestGraph()
    private val vm by lazy { DashboardViewModel(graph.observeDashboard, graph.observeSettings, graph.currentDay) }

    @Test
    fun weekShowsSevenDaysWithTodaysTotal() = runTest {
        graph.intake.entries.value = listOf(intakeEntry(ml = 600, timestamp = graph.clock.instant()))

        val week = vm.state.first { it?.week != null }!!.week!!

        assertThat(week.days).hasSize(7)
        assertThat(week.days.last { it.totalMl != null }.totalMl).isEqualTo(600)
        assertThat(week.isCurrent).isTrue()
        assertThat(week.firstDays).isTrue()
    }

    @Test
    fun switchingRangesShowsThatRange() = runTest {
        graph.intake.entries.value = listOf(intakeEntry(ml = 600, timestamp = graph.clock.instant()))

        vm.onIntent(DashboardIntent.SelectRange(DashboardRange.Month))
        assertThat(vm.state.first { it?.month != null }!!.month!!.totalMl).isEqualTo(600)

        vm.onIntent(DashboardIntent.SelectRange(DashboardRange.AllTime))
        assertThat(vm.state.first { it?.allTime != null }!!.allTime!!.totalMl).isEqualTo(600)
    }

    @Test
    fun previousGoesBackAWeek() = runTest {
        val current = vm.state.first { it?.week != null }!!.week!!.start

        vm.onIntent(DashboardIntent.Previous)

        assertThat(
            vm.state.first {
                it?.week != null && it.week!!.start != current
            }!!.week!!.start
        ).isEqualTo(current.minusWeeks(1))
    }
}
