package com.vipuljha.brim.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.DeviceStatus
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.testing.MainDispatcherRule
import com.vipuljha.brim.testing.TestGraph
import java.time.Duration
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class OnboardingViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val graph = TestGraph(UserSettings(onboardingCompleted = false))
    private val saved = SavedStateHandle()
    private val vm by lazy { OnboardingViewModel(graph.updateSettings, graph.setGoal, graph.device, saved) }

    @Test
    fun choicesSurviveTheProcessBeingKilled() = runTest {
        vm.onIntent(OnboardingIntent.Next)
        vm.onIntent(OnboardingIntent.SetGoal(2500))
        vm.setWake(LocalTime.of(6, 45))
        vm.onIntent(OnboardingIntent.SetStyle(StartStyle.Alarm))
        advanceUntilIdle()

        val restored = OnboardingViewModel(graph.updateSettings, graph.setGoal, graph.device, saved).state.value

        assertThat(restored.step).isEqualTo(OnboardingStep.Goal)
        assertThat(restored.goalMl).isEqualTo(2500)
        assertThat(restored.wake).isEqualTo(LocalTime.of(6, 45))
        assertThat(restored.style).isEqualTo(StartStyle.Alarm)
    }

    @Test
    fun stepsMoveForwardAndBack() = runTest {
        vm.onIntent(OnboardingIntent.Next)
        vm.onIntent(OnboardingIntent.Next)
        vm.onIntent(OnboardingIntent.Back)

        assertThat(vm.state.value.step).isEqualTo(OnboardingStep.Goal)
    }

    @Test
    fun finishingSavesEveryChoice() = runTest {
        vm.onIntent(OnboardingIntent.SetGoal(2500))
        vm.onIntent(OnboardingIntent.SetGlass(330))
        vm.onIntent(OnboardingIntent.SetOunces(true))
        vm.onIntent(OnboardingIntent.SetInterval(90))
        vm.onIntent(OnboardingIntent.SetStyle(StartStyle.Alarm))
        vm.setWake(LocalTime.of(6, 45))
        vm.setBed(LocalTime.of(23, 0))

        vm.effects.test {
            vm.onIntent(OnboardingIntent.Finish)
            assertThat(awaitItem()).isEqualTo(OnboardingEffect.Finished)
        }

        val saved = graph.settings.current.value
        assertThat(saved.onboardingCompleted).isTrue()
        assertThat(saved.glassSize).isEqualTo(Volume(330))
        assertThat(saved.unit).isEqualTo(VolumeUnit.FL_OZ)
        assertThat(saved.schedule.interval).isEqualTo(Duration.ofMinutes(90))
        assertThat(saved.schedule.window.start).isEqualTo(LocalTime.of(6, 45))
        assertThat(saved.schedule.window.end).isEqualTo(LocalTime.of(23, 0))
        assertThat(saved.alerts.style).isEqualTo(AlertStyle.ALARM)
        assertThat(saved.quickAddSizes.map { it.ml }).containsExactly(150, 330, 500).inOrder()
        assertThat(graph.goals.changes.value.single().goal).isEqualTo(Volume(2500))
    }

    @Test
    fun permissionRowsFollowThePhone() = runTest {
        graph.device.current.value = DeviceStatus(notificationsAllowed = true, exactAlarmsAllowed = false)
        vm.onIntent(OnboardingIntent.RequestExactAlarms)

        val permissions = vm.state.first { it.permissions.exactAlarms != PermissionStatus.NotAsked }.permissions

        assertThat(permissions.notifications).isEqualTo(PermissionStatus.Granted)
        assertThat(permissions.exactAlarms).isEqualTo(PermissionStatus.Denied)
    }

    @Test
    fun askingForAPermissionSendsTheRightEffect() = runTest {
        vm.effects.test {
            vm.onIntent(OnboardingIntent.RequestNotifications)
            assertThat(awaitItem()).isEqualTo(OnboardingEffect.RequestNotifications)
            vm.onIntent(OnboardingIntent.PickWake)
            assertThat(awaitItem()).isEqualTo(OnboardingEffect.PickTime(wake = true))
        }
    }

    @Test
    fun wakeAndBedTimesCantBeTheSame() = runTest {
        vm.setBed(vm.state.value.wake)

        assertThat(vm.state.value.bed).isNotEqualTo(vm.state.value.wake)
    }
}
