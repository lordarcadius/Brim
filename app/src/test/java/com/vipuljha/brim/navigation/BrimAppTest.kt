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
import androidx.compose.ui.test.performClick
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
        compose.setContent { BrimTheme { BrimApp(onboardingCompleted) } }
    }

    @Test
    fun startsOnHome_withAllFourTabs() {
        launch()

        compose.onNode(screen(R.string.nav_home)).assertIsDisplayed()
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

        compose.onNode(screen(R.string.nav_home)).assertIsDisplayed()
        compose.onNode(tab(R.string.nav_home)).assertIsSelected()
    }

    @Test
    fun onboarding_hidesTabsUntilGetStarted() {
        launch(onboardingCompleted = false)

        compose.onNode(screen(R.string.onboarding_title)).assertIsDisplayed()
        compose.onNode(tab(R.string.nav_dashboard)).assertDoesNotExist()

        compose.onNode(hasText(text(R.string.onboarding_get_started)) and hasClickAction()).performClick()

        compose.onNode(screen(R.string.nav_home)).assertIsDisplayed()
        compose.onNode(tab(R.string.nav_dashboard)).assertIsDisplayed()
    }
}
