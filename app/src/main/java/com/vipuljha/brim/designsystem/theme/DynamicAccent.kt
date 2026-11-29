package com.vipuljha.brim.designsystem.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

private fun contrast(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

/** Moves [color] toward black (on light backgrounds) or white (on dark ones) until it reaches [minimum]. */
fun ensureContrast(color: Color, background: Color, minimum: Float): Color {
    if (contrast(color, background) >= minimum) return color
    val target = if (background.luminance() > 0.4f) Color.Black else Color.White
    var step = 0.05f
    while (step <= 1f) {
        val candidate = lerp(color, target, step)
        if (contrast(candidate, background) >= minimum) return candidate
        step += 0.05f
    }
    return target
}

/** Replaces the accent family with one built from [primary], keeping water and status colors. */
fun BrimColors.withAccent(primary: Color): BrimColors {
    val card = glass.compositeOver(backgroundBottom)
    val button = ensureContrast(if (isDark) lerp(primary, Color.Black, 0.15f) else primary, onAccent, 4.5f)
    val accent = if (isDark) lerp(primary, Color.White, 0.25f) else primary
    val accentText =
        ensureContrast(if (isDark) lerp(primary, Color.White, 0.45f) else lerp(primary, Color.Black, 0.15f), card, 4.8f)
    return copy(
        button = button,
        accent = accent,
        accentText = accentText,
        accentSoft = accent.copy(alpha = if (isDark) 0.16f else 0.12f),
        buttonShadowTint = button
    )
}

/** One of the wallpaper's tonal palettes: tone 0 is white, 500 the mid tone, 1000 black (Android's scale). */
fun interface Tones {
    operator fun get(tone: Int): Color
}

/**
 * Every colour family follows the wallpaper: accents, water, heatmap, background and glow, at the
 * same lightness steps as the ocean palette, so contrast holds. Status colours (good, warn, danger)
 * keep their meaning and stay as they are.
 */
fun BrimColors.withPalette(primary: Tones, neutral: Tones): BrimColors {
    val accented = withAccent(if (isDark) primary[300] else primary[600])
    return if (isDark) {
        accented.copy(
            backgroundTop = lerp(neutral[900], Color.Black, 0.4f),
            backgroundBottom = neutral[900],
            backgroundGlow = primary[400].copy(alpha = 0.2f),
            water1 = primary[300],
            water2 = primary[500],
            water3 = primary[600],
            waterDeep = primary[700],
            heat1 = primary[800],
            heat2 = primary[700],
            heat3 = primary[600],
            toastAction = primary[200]
        )
    } else {
        accented.copy(
            backgroundTop = neutral[10],
            backgroundBottom = neutral[50],
            backgroundGlow = primary[200].copy(alpha = 0.42f),
            water1 = primary[200],
            water2 = primary[400],
            water3 = primary[500],
            waterDeep = primary[600],
            heat1 = primary[50],
            heat2 = primary[100],
            heat3 = primary[300],
            toastAction = primary[200]
        )
    }
}

/** The whole palette from the wallpaper (API 31+), used when "Match my wallpaper colours" is on. */
fun BrimColors.withWallpaperPalette(context: Context): BrimColors = withPalette(
    primary = { tone -> Color(context.getColor(accent1(tone))) },
    neutral = { tone -> Color(context.getColor(neutral2(tone))) }
)

private fun accent1(tone: Int): Int = when (tone) {
    10 -> android.R.color.system_accent1_10
    50 -> android.R.color.system_accent1_50
    100 -> android.R.color.system_accent1_100
    200 -> android.R.color.system_accent1_200
    300 -> android.R.color.system_accent1_300
    400 -> android.R.color.system_accent1_400
    500 -> android.R.color.system_accent1_500
    600 -> android.R.color.system_accent1_600
    700 -> android.R.color.system_accent1_700
    800 -> android.R.color.system_accent1_800
    else -> android.R.color.system_accent1_900
}

private fun neutral2(tone: Int): Int = when (tone) {
    10 -> android.R.color.system_neutral2_10
    50 -> android.R.color.system_neutral2_50
    100 -> android.R.color.system_neutral2_100
    800 -> android.R.color.system_neutral2_800
    else -> android.R.color.system_neutral2_900
}
