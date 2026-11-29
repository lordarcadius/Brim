package com.vipuljha.brim.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DynamicAccentTest {
    private fun ratio(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
    }

    @Test
    fun keepsAColorThatAlreadyPasses() {
        val dark = Color(0xFF1B63C6)
        assertThat(ensureContrast(dark, Color.White, 4.5f)).isEqualTo(dark)
    }

    @Test
    fun darkensAPaleAccentOnLightBackgrounds() {
        val pale = Color(0xFF9CC4FF)
        val fixed = ensureContrast(pale, Color.White, 4.5f)
        assertThat(ratio(fixed, Color.White)).isAtLeast(4.5f)
    }

    @Test
    fun lightensADeepAccentOnDarkBackgrounds() {
        val deep = Color(0xFF203A70)
        val background = Color(0xFF0E1A28)
        val fixed = ensureContrast(deep, background, 4.5f)
        assertThat(ratio(fixed, background)).isAtLeast(4.5f)
    }

    @Test
    fun accentColorsFromAWallpaperStayReadable() {
        val light = LightBrimColors.withAccent(primary = Color(0xFF7FA1C8))
        val card = Color(0xFFF4F8FB)
        assertThat(ratio(light.accentText, card)).isAtLeast(4.5f)
        assertThat(ratio(Color.White, light.button)).isAtLeast(4.5f)

        val dark = DarkBrimColors.withAccent(primary = Color(0xFF2B4A80))
        assertThat(ratio(dark.accentText, DarkBrimColors.backgroundBottom)).isAtLeast(4.5f)
        assertThat(ratio(Color.White, dark.button)).isAtLeast(4.5f)
    }

    // A green wallpaper palette: tone t has lightness t (0 = white ... 1000 = black).
    private val green = Tones { tone -> lerp(Color(0xFFEFFFF4), Color(0xFF00210F), tone / 1000f) }
    private val greenNeutral = Tones { tone -> lerp(Color(0xFFFBFDF9), Color(0xFF111411), tone / 1000f) }

    @Test
    fun theWholePaletteFollowsTheWallpaper() {
        val light = LightBrimColors.withPalette(green, greenNeutral)

        assertThat(light.waterDeep).isEqualTo(green[600])
        assertThat(light.water1).isEqualTo(green[200])
        assertThat(light.heat3).isEqualTo(green[300])
        assertThat(light.backgroundBottom).isEqualTo(greenNeutral[50])
        assertThat(light.backgroundGlow.copy(alpha = 1f)).isEqualTo(green[200])
        assertThat(light.water2).isNotEqualTo(LightBrimColors.water2)
    }

    @Test
    fun wallpaperWaterKeepsItsWhiteTextReadable() {
        for (colors in listOf(
            LightBrimColors.withPalette(green, greenNeutral),
            DarkBrimColors.withPalette(green, greenNeutral)
        )) {
            assertThat(ratio(Color.White, colors.waterDeep)).isAtLeast(4.5f)
            assertThat(ratio(colors.accentText, colors.glass.compositeOver(colors.backgroundBottom))).isAtLeast(4.5f)
        }
    }
}
