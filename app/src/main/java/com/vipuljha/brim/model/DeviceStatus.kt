package com.vipuljha.brim.model

/** What the phone allows right now, as far as reminders are concerned (DESIGN.md §8.16). */
data class DeviceStatus(
    val notificationsAllowed: Boolean = true,
    val reminderChannelsOn: Boolean = true,
    val exactAlarmsAllowed: Boolean = true,
    /** The app is set to "Restricted" in battery settings. */
    val backgroundRestricted: Boolean = false,
    /** The app is exempt from battery optimization ("Unrestricted"). */
    val batteryUnrestricted: Boolean = false,
    val fullScreenAllowed: Boolean = true,
    val manufacturer: String = ""
) {
    /** The single most important problem, in the order Home shows banners, or null when all is well. */
    fun topIssue(): DeviceIssue? = when {
        !notificationsAllowed -> DeviceIssue.NotificationsOff
        !reminderChannelsOn -> DeviceIssue.ChannelsOff
        !exactAlarmsAllowed -> DeviceIssue.ExactAlarmsOff
        backgroundRestricted -> DeviceIssue.BatteryRestricted
        else -> null
    }

    fun issueCount(style: AlertStyle): Int = listOf(
        !notificationsAllowed,
        !reminderChannelsOn,
        !exactAlarmsAllowed,
        backgroundRestricted,
        style.needsFullScreen && !fullScreenAllowed
    ).count { it }
}

enum class DeviceIssue { NotificationsOff, ChannelsOff, ExactAlarmsOff, BatteryRestricted }

val AlertStyle.needsFullScreen: Boolean get() = this == AlertStyle.FULL_SCREEN || this == AlertStyle.ALARM
