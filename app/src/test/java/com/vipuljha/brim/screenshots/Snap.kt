package com.vipuljha.brim.screenshots

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.vipuljha.brim.designsystem.components.BrimBackground
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.LocalIs24Hour
import org.robolectric.RuntimeEnvironment

/** Device sizes for the screenshot matrix (DESIGN.md §11). */
enum class Device(val qualifiers: String, val label: String) {
    Phone("w412dp-h915dp-xhdpi", "phone"),
    Foldable("w768dp-h1024dp-xhdpi", "foldable"),
    Tablet("w1280dp-h800dp-land-xhdpi", "tablet")
}

typealias ComposeRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

/**
 * Renders [content] on Brim's background and saves it to docs/design/[path].png.
 * Motion is reduced so animated screens settle into a stable frame.
 */
fun ComposeRule.snap(
    path: String,
    device: Device = Device.Phone,
    dark: Boolean = false,
    fontScale: Float = 1f,
    wholeScreen: Boolean = false,
    content: @Composable () -> Unit
) {
    RuntimeEnvironment.setQualifiers("+${device.qualifiers}")
    RuntimeEnvironment.setFontScale(fontScale)
    setContent {
        CompositionLocalProvider(LocalIs24Hour provides true) {
            BrimTheme(darkTheme = dark, reducedMotion = true) {
                BrimBackground { content() }
            }
        }
    }
    val suffix = buildString {
        append('-').append(device.label)
        append(if (dark) "-dark" else "-light")
        if (fontScale != 1f) append("-font").append(fontScale.toString().removeSuffix(".0"))
    }
    if (wholeScreen) captureScreenRoboImage("$path$suffix.png") else onRoot().captureRoboImage("$path$suffix.png")
}
