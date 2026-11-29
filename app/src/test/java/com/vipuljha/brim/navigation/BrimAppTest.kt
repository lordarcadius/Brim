package com.vipuljha.brim.navigation

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.theme.BrimTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrimAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun text(@StringRes id: Int) = compose.activity.getString(id)

    private fun screen(@StringRes title: Int): SemanticsMatcher = hasText(text(title)) and isHeading()

    private fun tab(@StringRes label: Int): SemanticsMatcher = hasText(text(label)) and hasClickAction()

    private fun launch(onboardingCompleted: Boolean = true) {
        compose.setContent { BrimTheme(reducedMotion = true) { BrimApp(PrototypeScreens, onboardingCompleted) } }
    }

    @Test
    fun startsOnHome_withAllFourTabs() {
        launch()

        compose.onNodeWithText("Log 250 ml").assertExists()
        TopLevelDestination.entries.forEach { compose.onNode(tab(it.label)).assertIsDisplayed() }
        compose.onNode(tab(R.string.nav_home)).assertIsSelected()
    }

    @Test
    fun selectingATab_showsItsScreenAndSelectsIt() {
        launch()

        compose.onNode(tab(R.string.nav_dashboard)).performClick()

        compose.onNode(screen(R.string.nav_dashboard)).assertIsDisplayed()
        compose.onNode(tab(R.string.nav_dashboard)).assertIsSelected()
    }

    @Test
    fun backFromATab_returnsHome() {
        launch()
        compose.onNode(tab(R.string.nav_history)).performClick()
        compose.waitForIdle()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Log 250 ml").assertExists()
        compose.onNode(tab(R.string.nav_home)).assertIsSelected()
    }

    @Test
    fun pushedScreensHideTheTabsAndBackReturns() {
        launch()
        compose.onNode(tab(R.string.nav_settings)).performClick()
        compose.onNodeWithText(text(R.string.settings_reliability)).performScrollTo().performClick()

        compose.onNode(screen(R.string.rel_title)).assertIsDisplayed()
        compose.onNode(tab(R.string.nav_dashboard)).assertDoesNotExist()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNode(screen(R.string.settings_title)).assertIsDisplayed()
    }

    @Test
    fun onboarding_hidesTabsUntilFinished() {
        launch(onboardingCompleted = false)

        compose.onNode(screen(R.string.onb_welcome_title)).assertIsDisplayed()
        compose.onNode(tab(R.string.nav_dashboard)).assertDoesNotExist()

        listOf(
            R.string.onb_get_started,
            R.string.action_continue,
            R.string.action_continue,
            R.string.onb_finish
        ).forEach {
            compose.onNodeWithText(text(it)).performClick()
            compose.waitForIdle()
        }

        compose.onNodeWithText("Log 250 ml").assertExists()
        compose.onNode(tab(R.string.nav_dashboard)).assertIsDisplayed()
    }
}
