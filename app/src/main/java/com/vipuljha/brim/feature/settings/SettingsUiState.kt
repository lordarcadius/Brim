package com.vipuljha.brim.feature.settings

import androidx.compose.runtime.Immutable
import com.vipuljha.brim.feature.home.PauseEnd
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableSet
import java.time.DayOfWeek
import java.time.LocalTime

enum class ThemeChoice { Automatic, Light, Dark }

enum class BackupStatus { Idle, Working, Saved, Failed }

@Immutable
data class SettingsUiState(
    val remindersOn: Boolean,
    val intervalMinutes: Int,
    val start: LocalTime,
    val end: LocalTime,
    val reliabilityIssues: Int,
    val goalMl: Int,
    val glassMl: Int,
    val quickAmountsMl: ImmutableList<Int>,
    val ounces: Boolean,
    val theme: ThemeChoice,
    val wallpaperColors: Boolean,
    val backup: BackupStatus = BackupStatus.Idle,
    val version: String,
    val showDesignLab: Boolean = false
)

sealed interface SettingsIntent {
    data object OpenReminders : SettingsIntent

    data object OpenReliability : SettingsIntent

    data object EditGoal : SettingsIntent

    data object EditGlass : SettingsIntent

    data object EditQuickAmounts : SettingsIntent

    data class SetOunces(val ounces: Boolean) : SettingsIntent

    data class SetTheme(val theme: ThemeChoice) : SettingsIntent

    data class SetWallpaperColors(val on: Boolean) : SettingsIntent

    data object SaveBackup : SettingsIntent

    data object RestoreBackup : SettingsIntent

    data object EraseAll : SettingsIntent

    data object OpenPrivacy : SettingsIntent

    data object OpenLicenses : SettingsIntent

    data object OpenDesignLab : SettingsIntent
}

/** The five ways a reminder can appear, in the order the style picker lists them. */
enum class StyleChoice(val needsPermission: Boolean) {
    Notification(false),
    Sticky(false),
    StickyNudge(false),
    FullScreen(true),
    Alarm(true)
}

@Immutable
data class RemindersUiState(
    val on: Boolean,
    val paused: PauseEnd?,
    val nextAt: LocalTime?,
    val minutesUntilNext: Int,
    val intervalMinutes: Int,
    val start: LocalTime,
    val end: LocalTime,
    val days: ImmutableSet<DayOfWeek>,
    val restartAfterDrink: Boolean,
    val style: StyleChoice,
    val snoozeMinutes: Int,
    val nagOn: Boolean,
    val nagRounds: Int = 2,
    val nagGapMinutes: Int = 15,
    val stickyRepost: Boolean = false,
    val alarmSoundName: String?,
    val vibrate: Boolean,
    val reliable: Boolean,
    val nowMinute: Int? = null
)

sealed interface RemindersIntent {
    data object Back : RemindersIntent

    data class SetOn(val on: Boolean) : RemindersIntent

    data object Pause : RemindersIntent

    data object Resume : RemindersIntent

    data class SetInterval(val minutes: Int) : RemindersIntent

    data object CustomInterval : RemindersIntent

    data object PickStart : RemindersIntent

    data object PickEnd : RemindersIntent

    data class ToggleDay(val day: DayOfWeek) : RemindersIntent

    data class SetRestart(val on: Boolean) : RemindersIntent

    data object OpenStyle : RemindersIntent

    data class SetSnooze(val minutes: Int) : RemindersIntent

    data class SetNag(val on: Boolean) : RemindersIntent

    data class SetStickyRepost(val on: Boolean) : RemindersIntent

    data object PickSound : RemindersIntent

    data class SetVibrate(val on: Boolean) : RemindersIntent

    data object OpenReliability : RemindersIntent
}

@Immutable
data class StyleUiState(val selected: StyleChoice, val fullScreenAllowed: Boolean, val deniedOnce: Boolean = false)

sealed interface StyleIntent {
    data object Back : StyleIntent

    data class Select(val style: StyleChoice) : StyleIntent
}

enum class PauseOption { Hour, Tomorrow, Indefinite }

@Immutable
data class PauseSheetState(
    val hourBackAt: LocalTime,
    val tomorrowAt: LocalTime,
    val tomorrowDay: DayOfWeek,
    val today: DayOfWeek
)

enum class BatteryState { Unrestricted, Optimized, Restricted }

enum class ReliabilityItem { Battery, Notifications, ExactAlarms, Channels, FullScreen }

@Immutable
data class ReliabilityUiState(
    val battery: BatteryState,
    val notificationsOn: Boolean,
    val exactAlarmsOn: Boolean,
    val channelsOn: Boolean,
    /** Null when the current style doesn't need it. */
    val fullScreenOn: Boolean?,
    val maker: String?
) {
    val problems: List<ReliabilityItem>
        get() = buildList {
            if (battery == BatteryState.Restricted) add(ReliabilityItem.Battery)
            if (!notificationsOn) add(ReliabilityItem.Notifications)
            if (!exactAlarmsOn) add(ReliabilityItem.ExactAlarms)
            if (!channelsOn) add(ReliabilityItem.Channels)
            if (fullScreenOn == false) add(ReliabilityItem.FullScreen)
        }
}

sealed interface ReliabilityIntent {
    data object Back : ReliabilityIntent

    data class Fix(val item: ReliabilityItem) : ReliabilityIntent

    data object OpenBatterySettings : ReliabilityIntent
}

object SettingsSamples {
    val settings = SettingsUiState(
        remindersOn = true,
        intervalMinutes = 60,
        start = LocalTime.of(7, 30),
        end = LocalTime.of(22, 30),
        reliabilityIssues = 0,
        goalMl = 2000,
        glassMl = 250,
        quickAmountsMl = persistentListOf(150, 330, 500),
        ounces = false,
        theme = ThemeChoice.Automatic,
        wallpaperColors = false,
        version = "0.1.0"
    )

    val reminders = RemindersUiState(
        on = true,
        paused = null,
        nextAt = LocalTime.of(14, 30),
        minutesUntilNext = 42,
        intervalMinutes = 60,
        start = LocalTime.of(7, 30),
        end = LocalTime.of(22, 30),
        days = DayOfWeek.entries.toImmutableSet(),
        restartAfterDrink = true,
        style = StyleChoice.Notification,
        snoozeMinutes = 10,
        nagOn = false,
        alarmSoundName = null,
        vibrate = true,
        reliable = true,
        nowMinute = 13 * 60 + 48
    )

    val style = StyleUiState(selected = StyleChoice.Notification, fullScreenAllowed = false)

    val pause = PauseSheetState(LocalTime.of(14, 48), LocalTime.of(7, 30), DayOfWeek.MONDAY, DayOfWeek.SUNDAY)

    val reliabilityProblem = ReliabilityUiState(
        battery = BatteryState.Restricted,
        notificationsOn = true,
        exactAlarmsOn = true,
        channelsOn = true,
        fullScreenOn = null,
        maker = "Samsung"
    )

    val reliabilityOk = reliabilityProblem.copy(battery = BatteryState.Unrestricted)
}
