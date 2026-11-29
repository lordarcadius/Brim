package com.vipuljha.brim.feature.alert

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vipuljha.brim.designsystem.components.BrimBackground
import com.vipuljha.brim.designsystem.rememberHaptics
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.mvi.CollectEffects
import dagger.hilt.android.AndroidEntryPoint

/** The full-screen reminder, shown over the lock screen for the Full screen and Alarm styles (PLAN §5.6). */
@AndroidEntryPoint
class AlertActivity : ComponentActivity() {
    private val viewModel: AlertViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        enableEdgeToEdge()
        viewModel.load(intent.getLongExtra(EXTRA_EVENT_ID, -1L))
        // Back counts as Later with the default snooze (PLAN D-25).
        onBackPressedDispatcher.addCallback(this) { viewModel.onIntent(AlertIntent.Snooze(viewModel.defaultSnooze())) }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            CollectEffects(viewModel.closes) { finish() }
            val haptics = rememberHaptics()
            BrimTheme {
                BrimBackground {
                    state?.let {
                        AlertScreen(it, onIntent = { intent ->
                            if (intent == AlertIntent.Drank) haptics.confirm()
                            viewModel.onIntent(intent)
                        })
                    }
                }
            }
        }
    }

    // singleTask: the next reminder's full-screen intent reaches this same screen.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.load(intent.getLongExtra(EXTRA_EVENT_ID, -1L))
    }

    companion object {
        private const val EXTRA_EVENT_ID = "eventId"

        fun intent(context: Context, eventId: Long): Intent = Intent(context, AlertActivity::class.java)
            .putExtra(EXTRA_EVENT_ID, eventId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}
