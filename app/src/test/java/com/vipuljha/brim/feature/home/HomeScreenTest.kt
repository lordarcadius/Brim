package com.vipuljha.brim.feature.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.LocalIs24Hour
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val intents = mutableListOf<HomeIntent>()

    private fun show(state: HomeUiState) {
        compose.setContent {
            CompositionLocalProvider(LocalIs24Hour provides true) {
                BrimTheme(darkTheme = false, reducedMotion = true) {
                    HomeScreen(state = state, onIntent = {
                        intents +=
                            it
                    })
                }
            }
        }
    }

    @Test
    fun logButtonLogsTheUsualGlass() {
        show(HomeSamples.typical)

        compose.onNodeWithText("Log 250 ml").performScrollTo().performClick()

        assertThat(intents).containsExactly(HomeIntent.Log(250))
    }

    @Test
    fun quickAmountsLogTheirOwnAmount() {
        show(HomeSamples.typical)

        compose.onNodeWithText("500 ml").performScrollTo().performClick()

        assertThat(intents).containsExactly(HomeIntent.Log(500))
    }

    @Test
    fun undoIsOfferedAfterALog() {
        show(HomeSamples.justLogged)

        compose.onNodeWithText("Added 250 ml").assertIsDisplayed()
        compose.onNodeWithText("Undo").performClick()

        assertThat(intents).contains(HomeIntent.Undo)
    }

    @Test
    fun showsHowMuchIsLeft() {
        show(HomeSamples.typical)

        compose.onNodeWithContentDescription("500 ml to go", substring = true).assertIsDisplayed()
    }

    @Test
    fun goalReachedReplacesTheStatsWithTheGoalCard() {
        show(HomeSamples.goalReached)

        compose.onNodeWithText("7 days in a row. Nicely done.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Pause today").performScrollTo().performClick()

        assertThat(intents).containsExactly(HomeIntent.OpenPause)
    }

    @Test
    fun pausedBannerResumesReminders() {
        show(HomeSamples.paused)

        compose.onNodeWithText("Reminders paused until 15:30").assertIsDisplayed()
        compose.onNodeWithText("Resume").performClick()

        assertThat(intents).containsExactly(HomeIntent.Resume)
    }

    @Test
    fun attentionBannerOffersAFix() {
        show(HomeSamples.attention)

        compose.onNodeWithText("Reminders may come late").assertIsDisplayed()
        compose.onNodeWithText("Fix").performClick()

        assertThat(intents).containsExactly(HomeIntent.Fix(ReliabilityIssue.ExactAlarmsOff))
    }

    @Test
    fun firstDayShowsTheFullGoalToGo() {
        show(HomeSamples.empty)

        compose.onNodeWithContentDescription("2,000 ml to go", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Starts today").performScrollTo().assertIsDisplayed()
    }
}
