package com.vipuljha.brim.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.icons.BrimIcons

enum class TopLevelDestination(val key: BrimKey, @param:StringRes val label: Int, val icon: ImageVector) {
    HOME(BrimKey.Home, R.string.nav_home, BrimIcons.Home),
    DASHBOARD(BrimKey.Dashboard, R.string.nav_dashboard, BrimIcons.Dashboard),
    HISTORY(BrimKey.History, R.string.nav_history, BrimIcons.History),
    SETTINGS(BrimKey.Settings, R.string.nav_settings, BrimIcons.Settings)
}
