package com.vipuljha.brim.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.vipuljha.brim.designsystem.rememberHaptics
import com.vipuljha.brim.ui.mvi.OnResume
import kotlinx.coroutines.delay

/**
 * Confirm when the user comes back from system settings having granted something, Reject when
 * nothing changed (DESIGN.md §5). Call the returned function just before opening the settings.
 */
@Composable
fun rememberPermissionReturn(granted: Int): () -> Unit {
    val haptics = rememberHaptics()
    val current by rememberUpdatedState(granted)
    var before by remember { mutableStateOf<Int?>(null) }
    var returns by remember { mutableIntStateOf(0) }
    OnResume { if (before != null) returns++ }
    LaunchedEffect(returns) {
        val start = before ?: return@LaunchedEffect
        // The refreshed status lands just after resume.
        delay(SETTLE_MILLIS)
        if (current > start) haptics.confirm() else haptics.reject()
        before = null
    }
    return { before = current }
}

private const val SETTLE_MILLIS = 600L
