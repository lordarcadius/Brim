package com.vipuljha.brim

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vipuljha.brim.domain.usecase.ObserveSettings
import com.vipuljha.brim.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the whole app needs before drawing: onboarding done or not, and the theme. */
data class AppUiState(val onboardingCompleted: Boolean, val theme: ThemeMode, val dynamicColor: Boolean)

@HiltViewModel
class MainViewModel @Inject constructor(observeSettings: ObserveSettings) : ViewModel() {
    /** Null until settings are read; the splash screen stays up until then. */
    val state: StateFlow<AppUiState?> = observeSettings()
        .map { AppUiState(it.onboardingCompleted, it.theme, it.dynamicColor) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
