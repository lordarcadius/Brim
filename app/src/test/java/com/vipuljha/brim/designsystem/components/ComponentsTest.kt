package com.vipuljha.brim.designsystem.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimTheme
import java.time.DayOfWeek
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComponentsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun primaryButtonClicksOnlyWhenEnabled() {
        var clicks = 0
        var enabled by mutableStateOf(true)
        compose.setContent {
            BrimTheme { PrimaryButton(text = "Log 250 ml", onClick = { clicks++ }, enabled = enabled) }
        }

        compose.onNodeWithText("Log 250 ml").performClick()
        enabled = false
        compose.onNodeWithText("Log 250 ml").assertIsNotEnabled().performClick()

        assertThat(clicks).isEqualTo(1)
    }

    @Test
    fun chipGroupSelectsTheTappedChip() {
        var selected by mutableIntStateOf(250)
        compose.setContent {
            BrimTheme {
                ChipGroup(
                    options = listOf(200, 250, 330).map { ChipOption(it, "$it") },
                    selected = selected,
                    onSelect = { selected = it }
                )
            }
        }

        compose.onNodeWithText("250").assertIsSelected()
        compose.onNodeWithText("330").performClick()

        compose.onNodeWithText("330").assertIsSelected()
        compose.onNodeWithText("250").assertIsNotSelected()
    }

    @Test
    fun segmentedControlSelectsTheTappedSegment() {
        var selected by mutableStateOf("ml")
        compose.setContent {
            BrimTheme {
                SegmentedControl(
                    options = listOf(ChipOption("ml", "ml"), ChipOption("oz", "fl oz")),
                    selected = selected,
                    onSelect = { selected = it }
                )
            }
        }

        compose.onNodeWithText("fl oz").performClick()

        compose.onNodeWithText("fl oz").assertIsSelected()
        assertThat(selected).isEqualTo("oz")
    }

    @Test
    fun switchRowTogglesFromAnywhereOnTheRow() {
        var on by mutableStateOf(false)
        compose.setContent { BrimTheme { SwitchRow(title = "Vibrate", checked = on, onCheckedChange = { on = it }) } }

        compose.onNodeWithText("Vibrate").performClick()

        assertThat(on).isTrue()
    }

    @Test
    fun switchExposesItsState() {
        compose.setContent { BrimTheme { SwitchRow(title = "Vibrate", checked = true, onCheckedChange = {}) } }

        compose.onNodeWithText("Vibrate").assertIsOn()
    }

    @Test
    fun stepperStopsAtItsLimits() {
        var value by mutableIntStateOf(5750)
        compose.setContent {
            BrimTheme {
                Stepper(
                    value = value,
                    valueText = "$value",
                    unit = "ml",
                    onValueChange = { value = it },
                    step = 250,
                    min = 500,
                    max = 6000,
                    decreaseLabel = "Decrease goal by 250 ml",
                    increaseLabel = "Increase goal by 250 ml"
                )
            }
        }

        compose.onNodeWithContentDescription("Increase goal by 250 ml").performClick()

        assertThat(value).isEqualTo(6000)
        compose.onNodeWithContentDescription("Increase goal by 250 ml").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Decrease goal by 250 ml").assertIsEnabled()
    }

    @Test
    fun dayTogglesUseFullDayNamesForAccessibility() {
        var days by mutableStateOf(setOf(DayOfWeek.MONDAY))
        compose.setContent {
            BrimTheme { DayToggles(selected = days, onToggle = { days = if (it in days) days - it else days + it }) }
        }

        compose.onNodeWithContentDescription("Monday").assertIsOn()
        compose.onNodeWithContentDescription("Tuesday").assertIsOff().performClick()

        assertThat(days).containsExactly(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)
    }

    @Test
    fun tabBarMarksTheSelectedTab() {
        var selected by mutableIntStateOf(0)
        val items = listOf(
            NavItem("Home", BrimIcons.Home),
            NavItem("Dashboard", BrimIcons.Dashboard)
        )
        compose.setContent {
            BrimTheme { TabBar(items = items, selectedIndex = selected, onSelect = { selected = it }) }
        }

        compose.onNodeWithText("Home").assertIsSelected()
        compose.onNodeWithText("Dashboard").performClick()

        compose.onNodeWithText("Dashboard").assertIsSelected()
    }
}
