package com.vipuljha.brim.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface BrimKey : NavKey {
    @Serializable
    data object Onboarding : BrimKey

    @Serializable
    data object Home : BrimKey

    @Serializable
    data object Dashboard : BrimKey

    @Serializable
    data object History : BrimKey

    @Serializable
    data object Settings : BrimKey
}
