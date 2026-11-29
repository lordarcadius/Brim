package com.vipuljha.brim.feature.onboarding

import androidx.compose.runtime.Immutable
import java.time.LocalTime

enum class OnboardingStep { Welcome, Goal, Reminders, Permissions }

enum class StartStyle { Notification, Alarm }

enum class PermissionStatus { NotAsked, Granted, Denied }

@Immutable
data class PermissionsState(
    val notifications: PermissionStatus = PermissionStatus.NotAsked,
    val exactAlarms: PermissionStatus = PermissionStatus.NotAsked,
    /** True once the battery check found nothing to change. */
    val batteryOk: Boolean = false,
    val fullScreen: PermissionStatus = PermissionStatus.NotAsked
) {
    val grantedCount: Int
        get() = listOf(notifications, exactAlarms, fullScreen).count { it == PermissionStatus.Granted } +
            if (batteryOk) 1 else 0
}

@Immutable
data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val goalMl: Int = 2000,
    val glassMl: Int = 250,
    val ounces: Boolean = false,
    val wake: LocalTime = LocalTime.of(7, 30),
    val bed: LocalTime = LocalTime.of(22, 30),
    val intervalMinutes: Int = 60,
    val style: StartStyle = StartStyle.Notification,
    val permissions: PermissionsState = PermissionsState()
)

sealed interface OnboardingIntent {
    data object Next : OnboardingIntent

    data object Back : OnboardingIntent

    data class SetGoal(val ml: Int) : OnboardingIntent

    data class SetGlass(val ml: Int) : OnboardingIntent

    data class SetOunces(val ounces: Boolean) : OnboardingIntent

    data object PickWake : OnboardingIntent

    data object PickBed : OnboardingIntent

    data class SetInterval(val minutes: Int) : OnboardingIntent

    data class SetStyle(val style: StartStyle) : OnboardingIntent

    data object RequestNotifications : OnboardingIntent

    data object RequestExactAlarms : OnboardingIntent

    data object CheckBattery : OnboardingIntent

    data object RequestFullScreen : OnboardingIntent

    data object Finish : OnboardingIntent
}

object OnboardingSamples {
    val welcome = OnboardingUiState()
    val goal = OnboardingUiState(step = OnboardingStep.Goal)
    val reminders = OnboardingUiState(step = OnboardingStep.Reminders)
    val permissions = OnboardingUiState(
        step = OnboardingStep.Permissions,
        permissions = PermissionsState(notifications = PermissionStatus.Granted)
    )
    val permissionsDenied = OnboardingUiState(
        step = OnboardingStep.Permissions,
        style = StartStyle.Alarm,
        permissions = PermissionsState(notifications = PermissionStatus.Denied, exactAlarms = PermissionStatus.Granted)
    )
}
