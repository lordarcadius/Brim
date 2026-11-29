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

/** Accent family from the wallpaper palette (API 31+), used when "Match my wallpaper colours" is on. */
fun BrimColors.withWallpaperAccent(context: Context): BrimColors {
    val id = if (isDark) android.R.color.system_accent1_300 else android.R.color.system_accent1_600
    return withAccent(Color(context.getColor(id)))
}
