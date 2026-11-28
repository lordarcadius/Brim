package com.vipuljha.brim.directions

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.vipuljha.brim.navigation.TopLevelDestination

@Composable
fun DirectionHomeFrame(containerColor: Color = MaterialTheme.colorScheme.surface, content: @Composable () -> Unit) {
    NavigationSuiteScaffold(
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = destination == TopLevelDestination.HOME
                NavigationSuiteItem(
                    selected = selected,
                    onClick = {},
                    icon = {
                        Icon(
                            painterResource(if (selected) destination.selectedIcon else destination.icon),
                            contentDescription = null
                        )
                    },
                    label = { Text(stringResource(destination.label)) }
                )
            }
        },
        navigationSuiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo()),
        containerColor = containerColor,
        content = content
    )
}
