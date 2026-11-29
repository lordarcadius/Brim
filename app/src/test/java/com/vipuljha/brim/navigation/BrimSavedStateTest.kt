package com.vipuljha.brim.navigation

import androidx.navigation3.runtime.NavKey
import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import org.junit.Test

class BrimSavedStateTest {
    private val json = Json { serializersModule = BrimSavedStateConfiguration.serializersModule }
    private val navKey = PolymorphicSerializer(NavKey::class)

    @Test
    fun everyKeySurvivesSaveAndRestore() {
        val keys = listOf(
            BrimKey.Onboarding,
            BrimKey.Home,
            BrimKey.Dashboard,
            BrimKey.History,
            BrimKey.Settings,
            BrimKey.Reminders,
            BrimKey.ReminderStyle,
            BrimKey.Reliability,
            BrimKey.Privacy,
            BrimKey.DesignLab
        )

        keys.forEach { key ->
            val restored = json.decodeFromString(navKey, json.encodeToString(navKey, key))
            assertThat(restored).isEqualTo(key)
        }
    }
}
