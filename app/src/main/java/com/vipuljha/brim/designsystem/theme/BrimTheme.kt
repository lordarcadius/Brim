package com.vipuljha.brim.designsystem.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

val LocalBrimColors = staticCompositionLocalOf { LightBrimColors }
val LocalBrimTypography = staticCompositionLocalOf { BrimTypography() }
val LocalBrimMotion = staticCompositionLocalOf { BrimMotion() }

/** True when the system's "Remove animations" setting is on (DESIGN.md §4.3). */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** Default color for text and icons inside a container. */
val LocalContentColor = staticCompositionLocalOf { Color.Unspecified }

object BrimTheme {
    val colors: BrimColors
        @Composable @ReadOnlyComposable
        get() = LocalBrimColors.current

    val type: BrimTypography
        @Composable @ReadOnlyComposable
        get() = LocalBrimTypography.current

    val motion: BrimMotion
        @Composable @ReadOnlyComposable
        get() = LocalBrimMotion.current

    val reducedMotion: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

@Composable
fun BrimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    motion: BrimMotion = BrimMotion(),
    reducedMotion: Boolean = rememberSystemReducedMotion(),
    content: @Composable () -> Unit
) {
    val base = if (darkTheme) DarkBrimColors else LightBrimColors
    val context = LocalContext.current
    val colors = if (dynamicColor && !LocalInspectionMode.current) {
        remember(base, context) { base.withWallpaperPalette(context) }
    } else {
        base
    }
    CompositionLocalProvider(
        LocalBrimColors provides colors,
        LocalBrimTypography provides BrimTypography(),
        LocalBrimMotion provides motion,
        LocalReducedMotion provides reducedMotion,
        LocalContentColor provides colors.ink,
        LocalTextSelectionColors provides
            TextSelectionColors(handleColor = colors.accent, backgroundColor = colors.accentSoft),
        content = content
    )
}

@Composable
private fun rememberSystemReducedMotion(): Boolean {
    if (LocalInspectionMode.current) return false
    val resolver = LocalContext.current.contentResolver
    var reduced by remember { mutableStateOf(animationsOff(resolver)) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = animationsOff(resolver)
            }
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}

private fun animationsOff(resolver: android.content.ContentResolver): Boolean =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
