package com.vipuljha.brim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.navigation.BrimApp
import com.vipuljha.brim.navigation.PrototypeScreens
import com.vipuljha.brim.ui.DebugPanel
import com.vipuljha.brim.ui.LocalDesignLab
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var debugPanels: Set<@JvmSuppressWildcards DebugPanel>

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalDesignLab provides debugPanels.firstOrNull()) {
                BrimTheme {
                    BrimApp(PrototypeScreens)
                }
            }
        }
    }
}
