package com.vipuljha.brim

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.navigation.BrimApp
import com.vipuljha.brim.navigation.PrototypeScreens
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BrimTheme {
                BrimApp(PrototypeScreens)
            }
        }
    }
}
