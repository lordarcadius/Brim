package com.vipuljha.brim.testing

import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.domain.usecase.DeleteIntake
import com.vipuljha.brim.domain.usecase.EditIntake
import com.vipuljha.brim.domain.usecase.GoalForDay
import com.vipuljha.brim.domain.usecase.LogIntake
import com.vipuljha.brim.domain.usecase.ObserveDashboard
import com.vipuljha.brim.domain.usecase.ObserveHistory
import com.vipuljha.brim.domain.usecase.ObserveSettings
import com.vipuljha.brim.domain.usecase.ObserveToday
import com.vipuljha.brim.domain.usecase.RestoreIntake
import com.vipuljha.brim.domain.usecase.SetGoal
import com.vipuljha.brim.domain.usecase.UndoLog
import com.vipuljha.brim.domain.usecase.UpdateSettings
import com.vipuljha.brim.model.DeviceStatus
import com.vipuljha.brim.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeDeviceStatusSource(initial: DeviceStatus = DeviceStatus()) : DeviceStatusSource {
    val current = MutableStateFlow(initial)
    override val status: StateFlow<DeviceStatus> = current
    var refreshes = 0

    override fun refresh() {
        refreshes++
    }
}

/** Real use cases over in-memory fakes, for ViewModel tests. */
class TestGraph(settings: UserSettings = UserSettings(onboardingCompleted = true), val clock: FakeClock = FakeClock()) {
    val goals = FakeGoalRepository()
    val intake = FakeIntakeRepository(goals)
    val events = FakeReminderEventRepository()
    val settings = FakeSettingsRepository(settings)
    val scheduler = FakeReminderScheduler()
    val transactions = ImmediateTransactionRunner()
    val currentDay = FakeCurrentDay(clock)
    val device = FakeDeviceStatusSource()

    val logIntake = LogIntake(intake, events, transactions, scheduler, clock)
    val undoLog = UndoLog(intake, scheduler)
    val deleteIntake = DeleteIntake(intake, scheduler)
    val restoreIntake = RestoreIntake(intake, events, scheduler)
    val editIntake = EditIntake(intake, scheduler, clock)
    val observeToday = ObserveToday(intake, events, goals, currentDay, Dispatchers.Unconfined)
    val observeHistory = ObserveHistory(intake, events, goals, Dispatchers.Unconfined)
    val observeDashboard = ObserveDashboard(intake, events, goals, currentDay, Dispatchers.Unconfined)
    val observeSettings = ObserveSettings(this.settings)
    val updateSettings = UpdateSettings(this.settings, events, scheduler, clock)
    val setGoal = SetGoal(goals, clock)
    val goalForDay = GoalForDay(goals)
}
