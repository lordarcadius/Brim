package com.vipuljha.brim.feature.home

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.DeviceStatus
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.MainDispatcherRule
import com.vipuljha.brim.testing.TestGraph
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun viewModel(graph: TestGraph) = HomeViewModel(
        observeToday = graph.observeToday,
        observeSettings = graph.observeSettings,
        observeDashboard = graph.observeDashboard,
        logIntake = graph.logIntake,
        undoLog = graph.undoLog,
        updateSettings = graph.updateSettings,
        device = graph.device,
        clock = graph.clock
    )

    @Test
    fun startsWithTodaysTotalAndGoal() = runTest {
        val graph = TestGraph()
        val vm = viewModel(graph)

        val state = vm.state.first { it != null }!!

        assertThat(state.intakeMl).isEqualTo(0)
        assertThat(state.goalMl).isEqualTo(2000)
        assertThat(state.glassMl).isEqualTo(250)
    }

    @Test
    fun loggingAddsToTodayAndOffersUndo() = runTest {
        val graph = TestGraph()
        val vm = viewModel(graph)
        vm.state.test {
            skipItems(1)
            vm.onIntent(HomeIntent.Log(250))
            val logged = expectMostRecentItem()!!
            assertThat(logged.intakeMl).isEqualTo(250)
            assertThat(logged.undoMl).isEqualTo(250)
            assertThat(logged.splashKey).isEqualTo(1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun undoRemovesTheLastLog() = runTest {
        val graph = TestGraph()
        val vm = viewModel(graph)
        vm.state.test {
            skipItems(1)
            vm.onIntent(HomeIntent.Log(330))
            vm.onIntent(HomeIntent.Undo)
            val state = expectMostRecentItem()!!
            assertThat(state.intakeMl).isEqualTo(0)
            assertThat(state.undoMl).isNull()
            cancelAndIgnoreRemainingEvents()
        }
        assertThat(graph.intake.entries.value).isEmpty()
    }

    @Test
    fun reachingTheGoalCelebratesOncePerDay() = runTest {
        val graph = TestGraph()
        val vm = viewModel(graph)
        vm.state.test {
            skipItems(1)
            vm.onIntent(HomeIntent.Log(1500))
            vm.onIntent(HomeIntent.Log(500))
            assertThat(expectMostRecentItem()!!.celebrateKey).isEqualTo(1)
            vm.onIntent(HomeIntent.Log(250))
            assertThat(expectMostRecentItem()!!.celebrateKey).isEqualTo(1)
            cancelAndIgnoreRemainingEvents()
        }
        assertThat(graph.settings.current.value.lastCelebratedDay).isNotNull()
    }

    @Test
    fun aPauseShowsTheBannerAndResumeClearsIt() = runTest {
        val until = Instant.parse("2026-11-29T14:30:00Z")
        val graph = TestGraph(UserSettings(onboardingCompleted = true, pause = PauseState.Until(until)))
        val vm = viewModel(graph)
        vm.state.test {
            val paused = expectMostRecentItem()!!
            assertThat(paused.banner).isInstanceOf(HomeBanner.Paused::class.java)
            vm.onIntent(HomeIntent.Resume)
            assertThat(expectMostRecentItem()!!.banner).isEqualTo(HomeBanner.None)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun aDeviceProblemShowsTheAttentionBanner() = runTest {
        val graph = TestGraph()
        graph.device.current.value = DeviceStatus(exactAlarmsAllowed = false)
        val vm = viewModel(graph)

        val state = vm.state.first { it != null }!!

        assertThat(state.banner).isEqualTo(HomeBanner.Attention(ReliabilityIssue.ExactAlarmsOff))
        assertThat((state.next as NextReminder.At).mayBeLate).isTrue()
    }

    @Test
    fun theNextReminderComesFromTheSchedule() = runTest {
        // 12:00 UTC is 13:00 in Berlin, inside the default 08:00–22:00 window.
        val graph =
            TestGraph(
                UserSettings(onboardingCompleted = true, scheduleChangedAt = Instant.parse("2026-11-29T11:30:00Z"))
            )
        val vm = viewModel(graph)

        val state = vm.state.first { it != null }!!

        val next = state.next as NextReminder.At
        assertThat(next.minutesUntil).isEqualTo(30)
    }

    @Test
    fun remindersOffShowsOff() = runTest {
        val base = UserSettings(onboardingCompleted = true)
        val graph = TestGraph(base.copy(schedule = base.schedule.copy(enabled = false)))
        val vm = viewModel(graph)

        assertThat(vm.state.first { it != null }!!.next).isEqualTo(NextReminder.Off)
    }

    @Test
    fun quickAmountsLeaveOutTheUsualGlass() = runTest {
        val graph = TestGraph(UserSettings(onboardingCompleted = true, glassSize = Volume(250)))
        val vm = viewModel(graph)

        assertThat(vm.state.first { it != null }!!.quickAmountsMl).containsExactly(150, 330, 500).inOrder()
    }

    @Test
    fun aDrinkTimedInTheFutureIsLoggedAtNowInsteadOfCrashing() = runTest {
        val graph = TestGraph()
        val vm = viewModel(graph)

        vm.addDrink(250, graph.clock.instant().plusSeconds(120))
        advanceUntilIdle()

        assertThat(graph.intake.entries.value.single().timestamp).isEqualTo(graph.clock.instant())
    }

    @Test
    fun undoExpiresEvenWhenHomeIsNotOnScreen() = runTest {
        val graph = TestGraph()
        val vm = viewModel(graph)
        vm.state.test {
            skipItems(1)
            vm.onIntent(HomeIntent.Log(250))
            assertThat(expectMostRecentItem()!!.undoMl).isEqualTo(250)
            advanceTimeBy(5_001)
            assertThat(expectMostRecentItem()!!.undoMl).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun undoLeavesADrinkThatWasEditedSince() = runTest {
        val graph = TestGraph()
        val vm = viewModel(graph)
        vm.state.test {
            skipItems(1)
            vm.onIntent(HomeIntent.Log(250))
            expectMostRecentItem()
            graph.intake.entries.value = graph.intake.entries.value.map { it.copy(amount = Volume(500)) }
            vm.onIntent(HomeIntent.Undo)
            cancelAndIgnoreRemainingEvents()
        }
        assertThat(graph.intake.entries.value.single().amount).isEqualTo(Volume(500))
    }

    @Test
    fun quickAmountsStayThreeWhenOneMatchesTheGlass() = runTest {
        val graph = TestGraph(
            UserSettings(
                onboardingCompleted = true,
                glassSize = Volume(330),
                quickAddSizes = listOf(150, 330, 500).map(::Volume)
            )
        )
        val vm = viewModel(graph)

        assertThat(vm.state.first { it != null }!!.quickAmountsMl).containsExactly(150, 250, 500).inOrder()
    }
}
