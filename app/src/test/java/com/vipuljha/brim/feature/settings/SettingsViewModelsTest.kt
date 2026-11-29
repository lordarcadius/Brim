package com.vipuljha.brim.feature.settings

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.domain.UserDataRepository
import com.vipuljha.brim.domain.usecase.EraseAllData
import com.vipuljha.brim.domain.usecase.ExportBackup
import com.vipuljha.brim.domain.usecase.RestoreBackup
import com.vipuljha.brim.model.AlertStyle
import com.vipuljha.brim.model.BackupImportResult
import com.vipuljha.brim.model.BackupProblem
import com.vipuljha.brim.model.DeviceStatus
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ThemeMode
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.testing.MainDispatcherRule
import com.vipuljha.brim.testing.TestGraph
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class SettingsViewModelsTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val graph = TestGraph()

    private object NoData : UserDataRepository {
        override suspend fun exportBackup() = "{}"
        override suspend fun importBackup(json: String) = BackupImportResult.Rejected(BackupProblem.NOT_A_BRIM_BACKUP)
        override suspend fun eraseAll() = Unit
    }

    private val settings by lazy {
        SettingsViewModel(
            graph.observeSettings,
            graph.currentDay,
            graph.goalForDay,
            graph.updateSettings,
            graph.setGoal,
            ExportBackup(NoData),
            RestoreBackup(NoData, graph.scheduler),
            EraseAllData(NoData, graph.scheduler),
            graph.device
        )
    }
    private val reminders by lazy {
        RemindersViewModel(graph.observeSettings, graph.observeToday, graph.updateSettings, graph.device, graph.clock)
    }

    @Test
    fun settingsReflectTheSavedValues() = runTest {
        graph.device.current.value = DeviceStatus(exactAlarmsAllowed = false)

        val state = settings.state.first { it != null }!!

        assertThat(state.goalMl).isEqualTo(2000)
        assertThat(state.reliabilityIssues).isEqualTo(1)
        assertThat(state.theme).isEqualTo(ThemeChoice.Automatic)
    }

    @Test
    fun changingUnitsThemeGoalAndGlassSavesThem() = runTest {
        settings.onIntent(SettingsIntent.SetOunces(true))
        settings.onIntent(SettingsIntent.SetTheme(ThemeChoice.Dark))
        settings.setGoal(2500)
        settings.setGlass(330)
        settings.setQuickAmounts(listOf(500, 150, 200))

        val saved = graph.settings.current.value
        assertThat(saved.unit).isEqualTo(VolumeUnit.FL_OZ)
        assertThat(saved.theme).isEqualTo(ThemeMode.DARK)
        assertThat(saved.glassSize).isEqualTo(Volume(330))
        assertThat(saved.quickAddSizes.map { it.ml }).containsExactly(150, 200, 500).inOrder()
        assertThat(graph.goals.changes.value.single().goal).isEqualTo(Volume(2500))
    }

    @Test
    fun aForeignFileIsRejected() = runTest {
        var ok: Boolean? = null
        settings.restore("not a backup") { ok = it }
        assertThat(ok).isFalse()
    }

    @Test
    fun remindersEditTheSchedule() = runTest {
        reminders.onIntent(RemindersIntent.SetInterval(90))
        reminders.onIntent(RemindersIntent.ToggleDay(DayOfWeek.SUNDAY))
        reminders.setTime(start = true, LocalTime.of(7, 30))
        reminders.onIntent(RemindersIntent.SetSnooze(15))
        reminders.onIntent(RemindersIntent.SetNag(true))
        reminders.onIntent(RemindersIntent.SetStickyRepost(true))

        val saved = graph.settings.current.value
        assertThat(saved.schedule.interval).isEqualTo(Duration.ofMinutes(90))
        assertThat(saved.schedule.days).doesNotContain(DayOfWeek.SUNDAY)
        assertThat(saved.schedule.window.start).isEqualTo(LocalTime.of(7, 30))
        assertThat(saved.alerts.defaultSnooze).isEqualTo(Duration.ofMinutes(15))
        assertThat(saved.alerts.nag.enabled).isTrue()
        assertThat(saved.alerts.stickyRepost).isTrue()
    }

    @Test
    fun customIntervalsNeverGoBelowFifteenMinutes() = runTest {
        reminders.setInterval(5)
        assertThat(graph.settings.current.value.schedule.interval).isEqualTo(Duration.ofMinutes(15))
    }

    @Test
    fun pausingForAnHourSetsAPause() = runTest {
        reminders.state.first { it != null }
        reminders.pause(PauseOption.Hour)
        assertThat(graph.settings.current.value.pause).isInstanceOf(PauseState.Until::class.java)
        assertThat(reminders.state.first { it?.paused != null }!!.paused).isNotNull()
    }

    @Test
    fun choosingAFullScreenStyleWithoutPermissionExplainsIt() = runTest {
        graph.device.current.value = DeviceStatus(fullScreenAllowed = false)
        val style = ReminderStyleViewModel(graph.observeSettings, graph.updateSettings, graph.device)

        style.onIntent(StyleIntent.Select(StyleChoice.Alarm))

        assertThat(style.effects.first()).isEqualTo(StyleEffect.ExplainFullScreen)
        assertThat(graph.settings.current.value.alerts.style).isEqualTo(AlertStyle.ALARM)
    }
}
