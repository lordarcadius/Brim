package com.vipuljha.brim.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.vipuljha.brim.R

@Composable
fun BrimApp(onboardingCompleted: Boolean = true) {
    val backStack = rememberNavBackStack(
        BrimSavedStateConfiguration,
        *initialBackStack(onboardingCompleted).toTypedArray()
    )
    val currentTab = backStack.currentTopLevel()

    NavigationSuiteScaffold(
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = destination == currentTab
                NavigationSuiteItem(
                    selected = selected,
                    onClick = { backStack.replaceWith(backStackFor(destination)) },
                    icon = {
                        Icon(
                            painter = painterResource(if (selected) destination.selectedIcon else destination.icon),
                            contentDescription = null
                        )
                    },
                    label = { Text(stringResource(destination.label)) }
                )
            }
        },
        navigationSuiteType = if (currentTab == null) {
            NavigationSuiteType.None
        } else {
            NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo())
        }
    ) {
        BrimNavDisplay(backStack)
    }
}

@Composable
private fun BrimNavDisplay(backStack: NavBackStack<NavKey>) {
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<BrimKey.Onboarding> {
                OnboardingPlaceholder(onGetStarted = { backStack.replaceWith(backStackFor(TopLevelDestination.HOME)) })
            }
            entry<BrimKey.Home> { PlaceholderScreen(R.string.nav_home) }
            entry<BrimKey.Dashboard> { PlaceholderScreen(R.string.nav_dashboard) }
            entry<BrimKey.History> { PlaceholderScreen(R.string.nav_history) }
            entry<BrimKey.Settings> { PlaceholderScreen(R.string.nav_settings) }
        }
    )
}
