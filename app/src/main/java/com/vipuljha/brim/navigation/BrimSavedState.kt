package com.vipuljha.brim.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

// Explicit registration avoids Nav3's reflection-based key serializer, which ships no R8 keep rules.
val BrimSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(BrimKey.Onboarding::class)
            subclass(BrimKey.Home::class)
            subclass(BrimKey.Dashboard::class)
            subclass(BrimKey.History::class)
            subclass(BrimKey.Settings::class)
            subclass(BrimKey.Reminders::class)
            subclass(BrimKey.ReminderStyle::class)
            subclass(BrimKey.Reliability::class)
            subclass(BrimKey.Privacy::class)
            subclass(BrimKey.DesignLab::class)
        }
    }
}
