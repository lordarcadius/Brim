package com.vipuljha.brim.designsystem.theme

import androidx.compose.ui.graphics.Color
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
}
