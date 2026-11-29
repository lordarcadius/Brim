package com.vipuljha.brim

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.model.ThemeMode
import com.vipuljha.brim.navigation.AppScreens
import com.vipuljha.brim.navigation.BrimApp
import com.vipuljha.brim.ui.DebugPanel
import com.vipuljha.brim.ui.LocalDesignLab
import com.vipuljha.brim.ui.LocalTabViewModelStoreOwner
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var debugPanels: Set<@JvmSuppressWildcards DebugPanel>

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // The splash stays until settings are read, so the first frame is already the right screen.
        installSplashScreen().setKeepOnScreenCondition { viewModel.state.value == null }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app by viewModel.state.collectAsStateWithLifecycle()
            val state = app ?: return@setContent
            val dark = when (state.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status and navigation bar icons follow the app theme, not just the phone's.
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(
                        Color.TRANSPARENT
                    )
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            CompositionLocalProvider(
                LocalDesignLab provides debugPanels.firstOrNull(),
                LocalTabViewModelStoreOwner provides this
            ) {
                BrimTheme(darkTheme = dark, dynamicColor = state.dynamicColor) {
                    // Erasing all data sends the app back to onboarding with a fresh back stack.
                    key(state.onboardingCompleted) {
                        BrimApp(AppScreens, onboardingCompleted = state.onboardingCompleted)
                    }
                }
            }
        }
    }
}
