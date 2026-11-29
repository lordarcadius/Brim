package com.vipuljha.brim.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class BrimColorsContrastTest {
    private fun contrast(foreground: Color, background: Color): Float {
        val a = foreground.compositeOver(background).luminance()
        val b = background.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    private fun assertReadable(name: String, foreground: Color, background: Color, minimum: Float = 4.5f) {
        val ratio = contrast(foreground, background)
        assertWithMessage("$name contrast is $ratio").that(ratio).isAtLeast(minimum)
    }

    private fun checkTheme(label: String, colors: BrimColors) {
        val card = colors.glass.compositeOver(colors.backgroundBottom)
        assertReadable("$label ink on glass", colors.ink, card)
        assertReadable("$label ink2 on glass", colors.ink2, card)
        assertReadable("$label ink2 on background", colors.ink2, colors.backgroundBottom)
        assertReadable("$label accentText on glass", colors.accentText, card)
        assertReadable("$label accentText on accentSoft", colors.accentText, colors.accentSoft.compositeOver(card))
        assertReadable("$label good on goodSoft", colors.good, colors.goodSoft.compositeOver(card))
        assertReadable("$label warnInk on warnBg", colors.warnInk, colors.warnBg.compositeOver(colors.backgroundBottom))
        assertReadable("$label warnSub on warnBg", colors.warnSub, colors.warnBg.compositeOver(colors.backgroundBottom))
        assertReadable("$label danger on glass", colors.danger, card)
        assertReadable("$label white on button", colors.onAccent, colors.button)
        assertReadable("$label white on toast", colors.onAccent, colors.toast)
        assertReadable("$label white on deep water", colors.onAccent, colors.waterDeep)
        assertReadable("$label sub-line on deep water", colors.onAccent.copy(alpha = 0.92f), colors.waterDeep)
    }

    @Test
    fun lightTextPairsMeetAa() = checkTheme("light", LightBrimColors)

    @Test
    fun darkTextPairsMeetAa() = checkTheme("dark", DarkBrimColors)
}
