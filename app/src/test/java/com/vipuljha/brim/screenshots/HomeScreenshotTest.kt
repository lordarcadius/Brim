package com.vipuljha.brim.screenshots

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vipuljha.brim.feature.home.HomeSamples
import com.vipuljha.brim.feature.home.HomeScreen
import com.vipuljha.brim.feature.home.HomeUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun home(
        name: String,
        state: HomeUiState,
        device: Device = Device.Phone,
        dark: Boolean = false,
        fontScale: Float = 1f
    ) = compose.snap("screens/home/$name", device, dark, fontScale) { HomeScreen(state, onIntent = {}) }

    @Test fun typicalLight() = home("typical", HomeSamples.typical)

    @Test fun typicalDark() = home("typical", HomeSamples.typical, dark = true)

    @Test fun justLoggedLight() = home("just-logged", HomeSamples.justLogged)

    @Test fun emptyLight() = home("first-day", HomeSamples.empty)

    @Test fun goalLight() = home("goal-reached", HomeSamples.goalReached)

    @Test fun goalDark() = home("goal-reached", HomeSamples.goalReached, dark = true)

    @Test fun pausedLight() = home("paused", HomeSamples.paused)

    @Test fun attentionDark() = home("attention", HomeSamples.attention, dark = true)

    @Test fun typicalLargeFont() = home("typical", HomeSamples.typical, fontScale = 2f)

    @Test fun foldable() = home("typical", HomeSamples.typical, Device.Foldable)

    @Test fun tablet() = home("typical", HomeSamples.typical, Device.Tablet)

    @Test fun tabletDark() = home("typical", HomeSamples.typical, Device.Tablet, dark = true)
}
