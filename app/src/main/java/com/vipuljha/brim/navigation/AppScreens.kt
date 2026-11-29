package com.vipuljha.brim.navigation

import androidx.compose.runtime.Composable
import com.vipuljha.brim.feature.dashboard.DashboardRoute
import com.vipuljha.brim.feature.history.HistoryRoute
import com.vipuljha.brim.feature.home.HomeRoute
import com.vipuljha.brim.feature.onboarding.OnboardingRoute
import com.vipuljha.brim.feature.settings.PrivacyScreen
import com.vipuljha.brim.feature.settings.ReliabilityRoute
import com.vipuljha.brim.feature.settings.ReminderStyleRoute
import com.vipuljha.brim.feature.settings.RemindersRoute
import com.vipuljha.brim.feature.settings.SettingsRoute
import com.vipuljha.brim.ui.LocalDesignLab

/** The real screens, backed by ViewModels and the database. */
object AppScreens : BrimScreens {
    @Composable
    override fun Onboarding(onFinished: () -> Unit) = OnboardingRoute(onFinished)

    @Composable
    override fun Home(navigator: Navigator) = HomeRoute(
        onOpenReminders = { navigator.open(BrimKey.Reminders) },
        onOpenHistory = { navigator.selectTab(TopLevelDestination.HISTORY) }
    )

    @Composable
    override fun Dashboard(navigator: Navigator) = DashboardRoute()

    @Composable
    override fun History(navigator: Navigator) = HistoryRoute()

    @Composable
    override fun Settings(navigator: Navigator) = SettingsRoute(
        onOpenReminders = { navigator.open(BrimKey.Reminders) },
        onOpenReliability = { navigator.open(BrimKey.Reliability) },
        onOpenPrivacy = { navigator.open(BrimKey.Privacy) },
        onOpenDesignLab = { navigator.open(BrimKey.DesignLab) }
    )

    @Composable
    override fun Reminders(navigator: Navigator) = RemindersRoute(
        onBack = { navigator.back(BrimKey.Reminders) },
        onOpenStyle = { navigator.open(BrimKey.ReminderStyle) },
        onOpenReliability = { navigator.open(BrimKey.Reliability) }
    )

    @Composable
    override fun ReminderStyle(navigator: Navigator) =
        ReminderStyleRoute(onBack = { navigator.back(BrimKey.ReminderStyle) })

    @Composable
    override fun Reliability(navigator: Navigator) = ReliabilityRoute(onBack = { navigator.back(BrimKey.Reliability) })

    @Composable
    override fun Privacy(navigator: Navigator) = PrivacyScreen(onBack = { navigator.back(BrimKey.Privacy) })

    @Composable
    override fun DesignLab(navigator: Navigator) {
        LocalDesignLab.current?.Content(onBack = { navigator.back(BrimKey.DesignLab) })
    }
}
