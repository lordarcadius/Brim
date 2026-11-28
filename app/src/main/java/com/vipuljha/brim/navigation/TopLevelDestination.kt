package com.vipuljha.brim.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vipuljha.brim.R

enum class TopLevelDestination(
    val key: BrimKey,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val selectedIcon: Int
) {
    HOME(BrimKey.Home, R.string.nav_home, R.drawable.ic_home, R.drawable.ic_home_filled),
    DASHBOARD(BrimKey.Dashboard, R.string.nav_dashboard, R.drawable.ic_insights, R.drawable.ic_insights),
    HISTORY(BrimKey.History, R.string.nav_history, R.drawable.ic_history, R.drawable.ic_history),
    SETTINGS(BrimKey.Settings, R.string.nav_settings, R.drawable.ic_settings, R.drawable.ic_settings_filled)
}
