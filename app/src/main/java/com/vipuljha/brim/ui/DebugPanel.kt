package com.vipuljha.brim.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** A debug-only screen. Release builds bind none; debug builds add the Design Lab. */
interface DebugPanel {
    @Composable
    fun Content(onBack: () -> Unit)
}

/** The Design Lab, when this build has one. */
val LocalDesignLab = staticCompositionLocalOf<DebugPanel?> { null }
