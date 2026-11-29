package com.vipuljha.brim.screenshots

import android.graphics.RuntimeShader
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.navigation.BrimApp
import com.vipuljha.brim.navigation.PrototypeScreens
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val GRADIENT_SHADER = """
    uniform float2 size;
    half4 main(float2 coord) {
        float2 uv = coord / size;
        return half4(uv.x, uv.y, 0.0, 1.0);
    }
"""

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SetupScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun agslShadersRenderInScreenshots() {
        compose.setContent {
            Box(
                Modifier
                    .testTag("shader")
                    .size(120.dp)
                    .drawWithCache {
                        val shader = RuntimeShader(GRADIENT_SHADER).apply {
                            setFloatUniform("size", size.width, size.height)
                        }
                        val brush = ShaderBrush(shader)
                        onDrawBehind { drawRect(brush) }
                    }
            )
        }

        val node = compose.onNodeWithTag("shader")
        val bitmap = node.captureToImage().asAndroidBitmap()
        val topLeft = Color(bitmap.getPixel(2, 2))
        val bottomRight = Color(bitmap.getPixel(bitmap.width - 3, bitmap.height - 3))

        assertThat(topLeft.red).isLessThan(0.1f)
        assertThat(topLeft.green).isLessThan(0.1f)
        assertThat(bottomRight.red).isGreaterThan(0.9f)
        assertThat(bottomRight.green).isGreaterThan(0.9f)
        node.captureRoboImage("setup/agsl-smoke.png")
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumPhone)
    fun appShellPhone() {
        compose.setContent { BrimTheme(reducedMotion = true) { BrimApp(PrototypeScreens) } }
        compose.onRoot().captureRoboImage("setup/app-shell-phone.png")
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.MediumTablet)
    fun appShellTablet() {
        compose.setContent { BrimTheme(reducedMotion = true) { BrimApp(PrototypeScreens) } }
        compose.onRoot().captureRoboImage("setup/app-shell-tablet.png")
    }
}
