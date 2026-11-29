package com.vipuljha.brim.screenshots

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.SheetPreviewFrame
import com.vipuljha.brim.feature.alert.AlertSamples
import com.vipuljha.brim.feature.alert.AlertScreen
import com.vipuljha.brim.feature.dashboard.DashboardSamples
import com.vipuljha.brim.feature.dashboard.DashboardScreen
import com.vipuljha.brim.feature.history.EditDrinkContent
import com.vipuljha.brim.feature.history.HistorySamples
import com.vipuljha.brim.feature.history.HistoryScreen
import com.vipuljha.brim.feature.home.AddDrinkContent
import com.vipuljha.brim.feature.home.AddDrinkState
import com.vipuljha.brim.feature.home.HomeSamples
import com.vipuljha.brim.feature.home.HomeScreen
import com.vipuljha.brim.feature.onboarding.OnboardingSamples
import com.vipuljha.brim.feature.onboarding.OnboardingScreen
import com.vipuljha.brim.feature.onboarding.OnboardingUiState
import com.vipuljha.brim.feature.settings.PauseContent
import com.vipuljha.brim.feature.settings.PrivacyScreen
import com.vipuljha.brim.feature.settings.ReliabilityScreen
import com.vipuljha.brim.feature.settings.ReminderStyleScreen
import com.vipuljha.brim.feature.settings.RemindersScreen
import com.vipuljha.brim.feature.settings.SettingsSamples
import com.vipuljha.brim.feature.settings.SettingsScreen
import com.vipuljha.brim.ui.TimePickerContent
import java.time.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun onboarding(name: String, state: OnboardingUiState, dark: Boolean = false, fontScale: Float = 1f) =
        compose.snap("screens/onboarding/$name", dark = dark, fontScale = fontScale) { OnboardingScreen(state, {}) }

    @Test fun onboardingWelcome() = onboarding("welcome", OnboardingSamples.welcome)

    @Test fun onboardingWelcomeDark() = onboarding("welcome", OnboardingSamples.welcome, dark = true)

    @Test fun onboardingGoal() = onboarding("goal", OnboardingSamples.goal)

    @Test fun onboardingGoalDark() = onboarding("goal", OnboardingSamples.goal, dark = true)

    @Test fun onboardingReminders() = onboarding("reminders", OnboardingSamples.reminders)

    @Test fun onboardingRemindersDark() = onboarding("reminders", OnboardingSamples.reminders, dark = true)

    @Test fun onboardingPermissions() = onboarding("permissions", OnboardingSamples.permissions)

    @Test fun onboardingPermissionsDenied() =
        onboarding("permissions-denied", OnboardingSamples.permissionsDenied, dark = true)

    @Test fun onboardingGoalLargeFont() = onboarding("goal", OnboardingSamples.goal, fontScale = 2f)

    @Test fun addDrinkSheet() = sheet("screens/home/add-drink", false)

    @Test fun addDrinkSheetDark() = sheet("screens/home/add-drink", true)

    @Test fun addDrinkSheetLargeFont() = sheet("screens/home/add-drink", false, fontScale = 2f)

    private fun sheet(name: String, dark: Boolean, fontScale: Float = 1f) =
        compose.snap(name, dark = dark, fontScale = fontScale) {
            Box {
                HomeScreen(HomeSamples.typical, {})
                SheetPreviewFrame(stringResource(R.string.add_title), stringResource(R.string.action_close)) {
                    AddDrinkContent(AddDrinkState(amountMl = 400, time = LocalTime.of(13, 48)), {}, {}, {})
                }
            }
        }

    @Test fun timePicker() = timePicker(false)

    @Test fun timePickerDark() = timePicker(true)

    private fun timePicker(dark: Boolean) = compose.snap("screens/reminders/time-picker", dark = dark) {
        Box {
            OnboardingScreen(OnboardingSamples.reminders, {})
            SheetPreviewFrame(
                stringResource(R.string.wake_time_title),
                stringResource(R.string.action_close),
                subtitle = stringResource(R.string.wake_time_body)
            ) {
                TimePickerContent(
                    LocalTime.of(
                        7,
                        30
                    ),
                    listOf(LocalTime.of(6, 30), LocalTime.of(7, 0), LocalTime.of(7, 30), LocalTime.of(8, 0)),
                    {
                    },
                    {}
                )
            }
        }
    }

    @Test fun history() = compose.snap("screens/history/typical") { HistoryScreen(HistorySamples.typical, {}) }

    @Test fun historyDark() = compose.snap("screens/history/typical", dark = true) {
        HistoryScreen(HistorySamples.typical, {})
    }

    @Test fun historyEmpty() = compose.snap("screens/history/empty") { HistoryScreen(HistorySamples.empty, {}) }

    @Test fun historyEmptyDark() = compose.snap("screens/history/empty", dark = true) {
        HistoryScreen(HistorySamples.empty, {})
    }

    @Test fun historyTablet() = compose.snap("screens/history/editing", Device.Tablet) {
        HistoryScreen(HistorySamples.editing, {})
    }

    @Test fun historyTabletDark() = compose.snap("screens/history/editing", Device.Tablet, dark = true) {
        HistoryScreen(HistorySamples.editing, {})
    }

    @Test fun editDrinkSheet() = editSheet(false)

    @Test fun editDrinkSheetDark() = editSheet(true)

    private fun editSheet(dark: Boolean) = compose.snap("screens/history/edit-drink", dark = dark) {
        val state = HistorySamples.editing
        Box {
            HistoryScreen(state.copy(edit = null), {})
            SheetPreviewFrame(stringResource(R.string.edit_title), stringResource(R.string.action_close)) {
                EditDrinkContent(state.edit!!, state.today, false, {})
            }
        }
    }

    @Test fun dashboardWeek() = compose.snap("screens/dashboard/week") { DashboardScreen(DashboardSamples.week, {}) }

    @Test fun dashboardWeekDark() = compose.snap("screens/dashboard/week", dark = true) {
        DashboardScreen(DashboardSamples.week, {})
    }

    @Test fun dashboardFirstDays() = compose.snap("screens/dashboard/first-days") {
        DashboardScreen(DashboardSamples.firstDays, {})
    }

    @Test fun dashboardMonth() = compose.snap("screens/dashboard/month") { DashboardScreen(DashboardSamples.month, {}) }

    @Test fun dashboardMonthDark() = compose.snap("screens/dashboard/month", dark = true) {
        DashboardScreen(DashboardSamples.month, {})
    }

    @Test fun dashboardAllTime() = compose.snap("screens/dashboard/all-time") {
        DashboardScreen(DashboardSamples.allTime, {})
    }

    @Test fun dashboardAllTimeDark() = compose.snap("screens/dashboard/all-time", dark = true) {
        DashboardScreen(DashboardSamples.allTime, {})
    }

    @Test fun dashboardTablet() = compose.snap("screens/dashboard/week", Device.Tablet) {
        DashboardScreen(DashboardSamples.week, {})
    }

    @Test fun dashboardLargeFont() = compose.snap("screens/dashboard/week", fontScale = 2f) {
        DashboardScreen(DashboardSamples.week, {})
    }

    @Test fun settings() = compose.snap("screens/settings/settings") { SettingsScreen(SettingsSamples.settings, {}) }

    @Test fun settingsDark() = compose.snap("screens/settings/settings", dark = true) {
        SettingsScreen(SettingsSamples.settings, {})
    }

    @Test fun reminders() = compose.snap("screens/settings/reminders") {
        RemindersScreen(SettingsSamples.reminders, {})
    }

    @Test fun remindersDark() = compose.snap("screens/settings/reminders", dark = true) {
        RemindersScreen(SettingsSamples.reminders, {})
    }

    @Test fun style() = compose.snap("screens/settings/style") { ReminderStyleScreen(SettingsSamples.style, {}) }

    @Test fun styleDark() = compose.snap("screens/settings/style", dark = true) {
        ReminderStyleScreen(SettingsSamples.style, {})
    }

    @Test fun pauseSheet() = pause(false)

    @Test fun pauseSheetDark() = pause(true)

    private fun pause(dark: Boolean) = compose.snap("screens/settings/pause", dark = dark) {
        Box {
            HomeScreen(HomeSamples.typical, {})
            SheetPreviewFrame(
                stringResource(R.string.pause_title),
                stringResource(R.string.action_close),
                subtitle = stringResource(R.string.pause_body)
            ) {
                PauseContent(SettingsSamples.pause, {}, {}, {})
            }
        }
    }

    @Test fun reliability() = compose.snap("screens/settings/reliability") {
        ReliabilityScreen(SettingsSamples.reliabilityProblem, {})
    }

    @Test fun reliabilityDark() = compose.snap("screens/settings/reliability", dark = true) {
        ReliabilityScreen(SettingsSamples.reliabilityProblem, {})
    }

    @Test fun reliabilityOk() = compose.snap("screens/settings/reliability-ok") {
        ReliabilityScreen(SettingsSamples.reliabilityOk, {})
    }

    @Test fun privacy() = compose.snap("screens/settings/privacy") { PrivacyScreen({}) }

    @Test fun alert() = compose.snap("screens/alert/reminder") { AlertScreen(AlertSamples.reminder, {}) }

    @Test fun alertDark() = compose.snap("screens/alert/reminder", dark = true) {
        AlertScreen(AlertSamples.reminder, {})
    }

    @Test fun alertAlarmDark() = compose.snap("screens/alert/alarm", dark = true) {
        AlertScreen(AlertSamples.alarm, {})
    }

    @Test fun alertLogged() = compose.snap("screens/alert/logged") { AlertScreen(AlertSamples.logged, {}) }

    @Test fun onboardingPermissionsLargeFont() = onboarding(
        "permissions",
        OnboardingSamples.permissions,
        fontScale = 2f
    )

    @Test fun historyLargeFont() = compose.snap("screens/history/typical", fontScale = 2f) {
        HistoryScreen(HistorySamples.typical, {})
    }

    @Test fun settingsLargeFont() = compose.snap("screens/settings/settings", fontScale = 2f) {
        SettingsScreen(SettingsSamples.settings, {})
    }

    @Test fun remindersLargeFont() = compose.snap("screens/settings/reminders", fontScale = 2f) {
        RemindersScreen(SettingsSamples.reminders, {})
    }

    @Test fun reliabilityLargeFont() = compose.snap("screens/settings/reliability", fontScale = 2f) {
        ReliabilityScreen(SettingsSamples.reliabilityProblem, {})
    }

    @Test fun alertLargeFont() = compose.snap("screens/alert/reminder", fontScale = 2f) {
        AlertScreen(AlertSamples.reminder, {})
    }
}
