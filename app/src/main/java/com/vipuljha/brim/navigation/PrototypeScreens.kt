package com.vipuljha.brim.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.vipuljha.brim.feature.dashboard.DashboardIntent
import com.vipuljha.brim.feature.dashboard.DashboardRange
import com.vipuljha.brim.feature.dashboard.DashboardSamples
import com.vipuljha.brim.feature.dashboard.DashboardScreen
import com.vipuljha.brim.feature.history.HistorySamples
import com.vipuljha.brim.feature.history.HistoryScreen
import com.vipuljha.brim.feature.home.HomeIntent
import com.vipuljha.brim.feature.home.HomeSamples
import com.vipuljha.brim.feature.home.HomeScreen
import com.vipuljha.brim.feature.onboarding.OnboardingIntent
import com.vipuljha.brim.feature.onboarding.OnboardingScreen
import com.vipuljha.brim.feature.onboarding.OnboardingStep
import com.vipuljha.brim.feature.onboarding.OnboardingUiState
import com.vipuljha.brim.feature.settings.PrivacyScreen
import com.vipuljha.brim.feature.settings.ReliabilityIntent
import com.vipuljha.brim.feature.settings.ReliabilityScreen
import com.vipuljha.brim.feature.settings.ReminderStyleScreen
import com.vipuljha.brim.feature.settings.RemindersIntent
import com.vipuljha.brim.feature.settings.RemindersScreen
import com.vipuljha.brim.feature.settings.SettingsIntent
import com.vipuljha.brim.feature.settings.SettingsSamples
import com.vipuljha.brim.feature.settings.SettingsScreen
import com.vipuljha.brim.feature.settings.StyleIntent
import com.vipuljha.brim.ui.LocalDesignLab

/**
 * Screens on fake data with working navigation, used until the screens are wired to real data.
 * Only navigation and a few local changes (logging, ranges, onboarding steps) respond.
 */
object PrototypeScreens : BrimScreens {
    @Composable
    override fun Onboarding(onFinished: () -> Unit) {
        var state by remember { mutableStateOf(OnboardingUiState()) }
        OnboardingScreen(state, onIntent = { intent ->
            state = when (intent) {
                OnboardingIntent.Next -> state.copy(
                    step = OnboardingStep.entries.getOrElse(state.step.ordinal + 1) {
                        state.step
                    }
                )

                OnboardingIntent.Back -> state.copy(
                    step = OnboardingStep.entries.getOrElse(state.step.ordinal - 1) {
                        state.step
                    }
                )

                is OnboardingIntent.SetGoal -> state.copy(goalMl = intent.ml)

                is OnboardingIntent.SetGlass -> state.copy(glassMl = intent.ml)

                is OnboardingIntent.SetOunces -> state.copy(ounces = intent.ounces)

                is OnboardingIntent.SetInterval -> state.copy(intervalMinutes = intent.minutes)

                is OnboardingIntent.SetStyle -> state.copy(style = intent.style)

                OnboardingIntent.Finish -> state.also { onFinished() }

                else -> state
            }
        })
    }

    @Composable
    override fun Home(navigator: Navigator) {
        var state by remember { mutableStateOf(HomeSamples.typical) }
        HomeScreen(state, onIntent = { intent ->
            when (intent) {
                is HomeIntent.Log -> state = state.copy(
                    intakeMl = state.intakeMl + intent.ml,
                    undoMl = intent.ml,
                    splashKey = state.splashKey + 1,
                    celebrateKey = if (state.intakeMl < state.goalMl &&
                        state.intakeMl + intent.ml >= state.goalMl
                    ) {
                        1
                    } else {
                        state.celebrateKey
                    }
                )

                HomeIntent.Undo -> state = state.copy(intakeMl = state.intakeMl - (state.undoMl ?: 0), undoMl = null)

                HomeIntent.DismissUndo -> state = state.copy(undoMl = null)

                HomeIntent.OpenReminders, HomeIntent.OpenPause -> navigator.open(BrimKey.Reminders)

                is HomeIntent.Fix -> navigator.open(BrimKey.Reliability)

                HomeIntent.OpenHistory -> navigator.selectTab(TopLevelDestination.HISTORY)

                else -> Unit
            }
        })
    }

    @Composable
    override fun Dashboard(navigator: Navigator) {
        var range by remember { mutableStateOf(DashboardRange.Week) }
        var bar by remember { mutableStateOf<Int?>(2) }
        val base = when (range) {
            DashboardRange.Week -> DashboardSamples.week
            DashboardRange.Month -> DashboardSamples.month
            DashboardRange.AllTime -> DashboardSamples.allTime
        }
        DashboardScreen(base.copy(selectedBar = bar), onIntent = { intent ->
            when (intent) {
                is DashboardIntent.SelectRange -> {
                    range = intent.range
                    bar = null
                }

                is DashboardIntent.SelectBar -> bar = intent.index

                else -> Unit
            }
        })
    }

    @Composable
    override fun History(navigator: Navigator) = HistoryScreen(HistorySamples.typical, onIntent = {})

    @Composable
    override fun Settings(navigator: Navigator) {
        SettingsScreen(
            SettingsSamples.settings.copy(
                showDesignLab = LocalDesignLab.current != null
            ),
            onIntent = { intent ->
                when (intent) {
                    SettingsIntent.OpenReminders -> navigator.open(BrimKey.Reminders)
                    SettingsIntent.OpenReliability -> navigator.open(BrimKey.Reliability)
                    SettingsIntent.OpenPrivacy -> navigator.open(BrimKey.Privacy)
                    SettingsIntent.OpenDesignLab -> navigator.open(BrimKey.DesignLab)
                    else -> Unit
                }
            }
        )
    }

    @Composable
    override fun Reminders(navigator: Navigator) {
        RemindersScreen(SettingsSamples.reminders, onIntent = { intent ->
            when (intent) {
                RemindersIntent.Back -> navigator.back()
                RemindersIntent.OpenStyle -> navigator.open(BrimKey.ReminderStyle)
                RemindersIntent.OpenReliability -> navigator.open(BrimKey.Reliability)
                else -> Unit
            }
        })
    }

    @Composable
    override fun ReminderStyle(navigator: Navigator) {
        var state by remember { mutableStateOf(SettingsSamples.style) }
        ReminderStyleScreen(state, onIntent = { intent ->
            when (intent) {
                StyleIntent.Back -> navigator.back()
                is StyleIntent.Select -> state = state.copy(selected = intent.style)
            }
        })
    }

    @Composable
    override fun Reliability(navigator: Navigator) {
        ReliabilityScreen(SettingsSamples.reliabilityProblem, onIntent = {
            if (it ==
                ReliabilityIntent.Back
            ) {
                navigator.back()
            }
        })
    }

    @Composable
    override fun Privacy(navigator: Navigator) = PrivacyScreen(onBack = { navigator.back() })

    @Composable
    override fun DesignLab(navigator: Navigator) {
        LocalDesignLab.current?.Content(onBack = { navigator.back() })
    }
}
