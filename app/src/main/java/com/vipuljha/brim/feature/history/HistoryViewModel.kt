package com.vipuljha.brim.feature.history

import androidx.lifecycle.viewModelScope
import com.vipuljha.brim.domain.CurrentDay
import com.vipuljha.brim.domain.usecase.DeleteIntake
import com.vipuljha.brim.domain.usecase.EditIntake
import com.vipuljha.brim.domain.usecase.LogIntake
import com.vipuljha.brim.domain.usecase.ObserveHistory
import com.vipuljha.brim.domain.usecase.ObserveSettings
import com.vipuljha.brim.domain.usecase.RestoreIntake
import com.vipuljha.brim.feature.home.timeline
import com.vipuljha.brim.model.DaySummary
import com.vipuljha.brim.model.IntakeEntry
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface HistoryEffect {
    data class PickTime(val current: LocalTime) : HistoryEffect

    data class PickDay(val current: LocalDate) : HistoryEffect
}

private data class HistoryLocal(val edit: EditDrinkState? = null, val deleted: IntakeEntry? = null)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    observeHistory: ObserveHistory,
    observeSettings: ObserveSettings,
    currentDay: CurrentDay,
    private val logIntake: LogIntake,
    private val editIntake: EditIntake,
    private val deleteIntake: DeleteIntake,
    private val restoreIntake: RestoreIntake,
    private val clock: Clock
) : MviViewModel<HistoryUiState?, HistoryIntent, HistoryEffect>() {
    private val local = MutableStateFlow(HistoryLocal())
    private var days: List<DaySummary> = emptyList()

    override val state: StateFlow<HistoryUiState?> = combine(
        observeHistory(),
        observeSettings(),
        currentDay.changes(),
        local
    ) {
            history,
            settings,
            today,
            local
        ->
        days = history
        val snooze = settings.alerts.defaultSnooze.toMinutes().toInt()
        HistoryUiState(
            today = today,
            days = history.sortedByDescending { it.date }
                .filter { it.entries.isNotEmpty() || it.events.isNotEmpty() }
                .map { day ->
                    HistoryDay(day.date, day.total.ml, day.goal.ml, timeline(day, clock.zone, snooze).toImmutableList())
                }
                .filter { it.items.isNotEmpty() }
                .toImmutableList(),
            ounces = settings.unit == VolumeUnit.FL_OZ,
            glassMl = settings.glassSize.ml,
            edit = local.edit,
            undoMl = local.deleted?.amount?.ml
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    override fun onIntent(intent: HistoryIntent) {
        when (intent) {
            is HistoryIntent.OpenDrink -> open(intent.id)

            is HistoryIntent.SetAmount -> local.update {
                it.copy(edit = it.edit?.copy(amountMl = intent.ml, changed = true))
            }

            HistoryIntent.PickTime -> local.value.edit?.let { emit(HistoryEffect.PickTime(it.time)) }

            HistoryIntent.PickDay -> local.value.edit?.let { emit(HistoryEffect.PickDay(it.date)) }

            HistoryIntent.Save -> save()

            HistoryIntent.DeleteEdited -> local.value.edit?.let { delete(it.id) }

            HistoryIntent.CloseEdit -> local.update { it.copy(edit = null) }

            is HistoryIntent.Delete -> delete(intent.id)

            HistoryIntent.Undo -> undo()

            is HistoryIntent.LogGlass -> viewModelScope.launch { logIntake(Volume(intent.ml)) }
        }
    }

    fun setTime(time: LocalTime) = local.update { it.copy(edit = it.edit?.copy(time = time, changed = true)) }

    fun setDate(date: LocalDate) = local.update { it.copy(edit = it.edit?.copy(date = date, changed = true)) }

    fun dismissUndo() = local.update { it.copy(deleted = null) }

    private fun open(id: Long) {
        val entry = days.asSequence().flatMap { it.entries }.firstOrNull { it.id == id } ?: return
        val local = entry.timestamp.atZone(clock.zone)
        this.local.update {
            it.copy(
                edit = EditDrinkState(
                    id = id,
                    amountMl = entry.amount.ml,
                    time = local.toLocalTime().withSecond(0).withNano(0),
                    date = local.toLocalDate(),
                    fromReminder = entry.source == IntakeSource.REMINDER
                )
            )
        }
    }

    private fun save() {
        val edit = local.value.edit ?: return
        local.update { it.copy(edit = null) }
        // A drink can't be moved into the future; a time ahead of now saves as now.
        val now = clock.instant().atZone(clock.zone).withSecond(0).withNano(0)
        val future = LocalDateTime.of(edit.date, edit.time) > now.toLocalDateTime()
        val date = if (future) now.toLocalDate() else edit.date
        val time = if (future) now.toLocalTime() else edit.time
        viewModelScope.launch { editIntake(edit.id, Volume(edit.amountMl), date, time) }
    }

    private fun delete(id: Long) {
        viewModelScope.launch {
            val removed = deleteIntake(id) ?: return@launch
            local.update { it.copy(edit = if (it.edit?.id == id) null else it.edit, deleted = removed) }
        }
    }

    private fun undo() {
        val entry = local.value.deleted ?: return
        local.update { it.copy(deleted = null) }
        viewModelScope.launch { restoreIntake(entry) }
    }
}
