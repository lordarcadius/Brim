package com.vipuljha.brim.screenshots

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertWithMessage
import com.vipuljha.brim.designsystem.components.BrimBackground
import com.vipuljha.brim.designsystem.theme.BrimTheme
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
import com.vipuljha.brim.feature.settings.PrivacyScreen
import com.vipuljha.brim.feature.settings.ReliabilityScreen
import com.vipuljha.brim.feature.settings.ReminderStyleScreen
import com.vipuljha.brim.feature.settings.RemindersScreen
import com.vipuljha.brim.feature.settings.SettingsSamples
import com.vipuljha.brim.feature.settings.SettingsScreen
import com.vipuljha.brim.ui.LocalIs24Hour
import java.time.LocalTime
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/**
 * Every control on every screen has a label and a touch area of at least 48 dp each way.
 * The phone is extra tall so whole screens are laid out and checked.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccessibilityChecksTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun check(dark: Boolean = false, fontScale: Float = 1f, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("+w412dp-h2600dp-xhdpi")
        RuntimeEnvironment.setFontScale(fontScale)
        compose.setContent {
            CompositionLocalProvider(LocalIs24Hour provides true) {
                BrimTheme(darkTheme = dark, reducedMotion = true) {
                    BrimBackground { content() }
                }
            }
        }
        val density = compose.density.density
        val controls = compose.onAllNodes(interactive).fetchSemanticsNodes()
        val problems = controls.mapNotNull { node ->
            val bounds = node.touchBoundsInRoot
            val width = bounds.width / density
            val height = bounds.height / density
            when {
                label(node).isBlank() -> "unlabelled control at ${bounds.topLeft}"

                width < MIN_TARGET_DP || height < MIN_TARGET_DP ->
                    "\"${label(node)}\" is ${width.toInt()}×${height.toInt()} dp"

                else -> null
            }
        }
        assertWithMessage("Accessibility problems").that(problems).isEmpty()
    }

    private val interactive = SemanticsMatcher("is interactive") {
        SemanticsActions.OnClick in it.config && SemanticsProperties.Disabled !in it.config
    }

    private fun label(node: SemanticsNode): String = listOfNotNull(
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" "),
        node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text },
        node.config.getOrNull(SemanticsProperties.EditableText)?.text
    ).joinToString(" ")

    @Test fun onboardingWelcome() = check { OnboardingScreen(OnboardingSamples.welcome, {}) }

    @Test fun onboardingGoal() = check { OnboardingScreen(OnboardingSamples.goal, {}) }

    @Test fun onboardingReminders() = check { OnboardingScreen(OnboardingSamples.reminders, {}) }

    @Test fun onboardingPermissions() = check { OnboardingScreen(OnboardingSamples.permissions, {}) }

    @Test fun home() = check { HomeScreen(HomeSamples.typical, {}) }

    @Test fun homeDark() = check(dark = true) { HomeScreen(HomeSamples.typical, {}) }

    @Test fun homeLargeFont() = check(fontScale = 2f) { HomeScreen(HomeSamples.typical, {}) }

    @Test fun homeGoalReached() = check { HomeScreen(HomeSamples.goalReached, {}) }

    @Test fun addDrink() = check {
        Column { AddDrinkContent(AddDrinkState(amountMl = 400, time = LocalTime.of(13, 48)), {}, {}, {}) }
    }

    @Test fun history() = check { HistoryScreen(HistorySamples.typical, {}) }

    @Test fun historyDark() = check(dark = true) { HistoryScreen(HistorySamples.typical, {}) }

    @Test fun editDrink() = check {
        Column { EditDrinkContent(HistorySamples.editing.edit!!, HistorySamples.editing.today, false, {}) }
    }

    @Test fun dashboardWeek() = check { DashboardScreen(DashboardSamples.week, {}) }

    @Test fun dashboardMonth() = check { DashboardScreen(DashboardSamples.month, {}) }

    @Test fun dashboardAllTime() = check(dark = true) { DashboardScreen(DashboardSamples.allTime, {}) }

    @Test fun settings() = check { SettingsScreen(SettingsSamples.settings, {}) }

    @Test fun reminders() = check { RemindersScreen(SettingsSamples.reminders, {}) }

    @Test fun remindersDark() = check(dark = true) { RemindersScreen(SettingsSamples.reminders, {}) }

    @Test fun style() = check { ReminderStyleScreen(SettingsSamples.style, {}) }

    @Test fun reliability() = check { ReliabilityScreen(SettingsSamples.reliabilityProblem, {}) }

    @Test fun privacy() = check { PrivacyScreen({}) }

    @Test fun alert() = check { AlertScreen(AlertSamples.reminder, {}) }

    @Test
    fun theCheckCatchesAnUnlabelledControl() {
        assertThrows(AssertionError::class.java) { check { Box(Modifier.size(20.dp).clickable {}) } }
    }

    @Test fun alertDark() = check(dark = true) { AlertScreen(AlertSamples.alarm, {}) }
}

private const val MIN_TARGET_DP = 47.5f
