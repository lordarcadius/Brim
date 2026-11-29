package com.vipuljha.brim.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NotificationPermissionTest {
    private fun decide(sdk: Int = 36, enabled: Boolean = false, asked: Boolean = false, rationale: Boolean = false) =
        notificationRequest(sdk, enabled, asked, rationale)

    @Test
    fun theFirstTapShowsTheSystemDialog() {
        assertThat(decide()).isEqualTo(NotificationRequest.ShowDialog)
    }

    @Test
    fun afterOneDenialAndroidStillLetsUsAsk() {
        assertThat(decide(asked = true, rationale = true)).isEqualTo(NotificationRequest.ShowDialog)
    }

    @Test
    fun onceBlockedOnlySettingsCanChangeIt() {
        assertThat(decide(asked = true, rationale = false)).isEqualTo(NotificationRequest.OpenSettings)
    }

    @Test
    fun beforeAndroid13ThereIsNoDialog() {
        assertThat(decide(sdk = 32)).isEqualTo(NotificationRequest.OpenSettings)
    }

    @Test
    fun nothingToDoWhenAlreadyOn() {
        assertThat(decide(enabled = true)).isEqualTo(NotificationRequest.None)
    }

    @Test
    fun blockedMeansAskedAndNoRationale() {
        assertThat(notificationsBlocked(sdk = 36, enabled = false, asked = true, rationale = false)).isTrue()
        assertThat(notificationsBlocked(sdk = 36, enabled = false, asked = false, rationale = false)).isFalse()
        assertThat(notificationsBlocked(sdk = 36, enabled = true, asked = true, rationale = false)).isFalse()
        assertThat(notificationsBlocked(sdk = 32, enabled = false, asked = false, rationale = false)).isTrue()
    }
}
