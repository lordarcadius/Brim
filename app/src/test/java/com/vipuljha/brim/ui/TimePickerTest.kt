package com.vipuljha.brim.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.designsystem.theme.BrimTheme
import java.time.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimePickerTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun typingTwoDigitsGivesATwoDigitHourAndMinute() {
        var time by mutableStateOf(LocalTime.of(7, 30))
        compose.setContent {
            BrimTheme {
                Column { TimePickerContent(time, emptyList(), { time = it }, {}) }
            }
        }
        compose.onNodeWithText("Type a time").performClick()

        compose.onNodeWithContentDescription("Hour").performClick()
        compose.onNodeWithContentDescription("Hour").performTextInput("1")
        compose.onNodeWithContentDescription("Hour").performTextInput("3")
        compose.onNodeWithContentDescription("Minute").performClick()
        compose.onNodeWithContentDescription("Minute").performTextInput("4")
        compose.onNodeWithContentDescription("Minute").performTextInput("5")
        compose.waitForIdle()

        assertThat(time).isEqualTo(LocalTime.of(13, 45))
    }
}
