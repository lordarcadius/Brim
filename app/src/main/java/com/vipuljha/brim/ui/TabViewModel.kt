package com.vipuljha.brim.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner

/** The activity, provided so the four tabs keep their ViewModels when the user switches tabs. */
val LocalTabViewModelStoreOwner = staticCompositionLocalOf<ViewModelStoreOwner?> { null }

/**
 * A tab's ViewModel, kept for the whole activity instead of one visit to the tab: coming back shows
 * the last state at once rather than an empty frame while data loads again.
 */
@Composable
inline fun <reified VM : ViewModel> tabViewModel(): VM =
    hiltViewModel(checkNotNull(LocalTabViewModelStoreOwner.current ?: LocalViewModelStoreOwner.current))
