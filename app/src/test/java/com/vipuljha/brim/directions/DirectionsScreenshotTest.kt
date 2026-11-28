package com.vipuljha.brim.directions

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.MediumPhone)
class DirectionsScreenshotTest(private val direction: Direction, private val dark: Boolean) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} dark={1}")
        fun parameters(): List<Array<Any>> = Direction.entries.flatMap { listOf(arrayOf(it, false), arrayOf(it, true)) }
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val folder = direction.name.replace(Regex("([a-z])([A-Z])"), "$1-$2").lowercase()
    private val theme = if (dark) "dark" else "light"

    @Test
    fun home() {
        compose.setContent { DirectionTheme(direction, dark) { DirectionHomeFrame { Home(direction) } } }
        compose.onRoot().captureRoboImage("directions/$folder/home-$theme.png")
    }

    @Test
    fun alert() {
        compose.setContent { DirectionTheme(direction, dark) { Alert(direction) } }
        compose.onRoot().captureRoboImage("directions/$folder/alert-$theme.png")
    }

    @Composable
    private fun Home(direction: Direction) = when (direction) {
        Direction.StillWater -> StillWaterHome(SampleDay())
        Direction.DeepCurrent -> DeepCurrentHome(SampleDay())
        Direction.Lagoon -> LagoonHome(SampleDay())
    }

    @Composable
    private fun Alert(direction: Direction) = when (direction) {
        Direction.StillWater -> StillWaterAlert(SampleAlert())
        Direction.DeepCurrent -> DeepCurrentAlert(SampleAlert())
        Direction.Lagoon -> LagoonAlert(SampleAlert())
    }
}
