package com.vipuljha.brim.feature.history

import androidx.compose.runtime.Immutable
import com.vipuljha.brim.ui.TimelineItem
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class HistoryDay(val date: LocalDate, val totalMl: Int, val goalMl: Int, val items: ImmutableList<TimelineItem>) {
    val percent: Int get() = if (goalMl <= 0) 0 else totalMl * 100 / goalMl
    val goalMet: Boolean get() = totalMl >= goalMl
}

@Immutable
data class EditDrinkState(
    val id: Long,
    val amountMl: Int,
    val time: LocalTime,
    val date: LocalDate,
    val fromReminder: Boolean,
    val changed: Boolean = false
)

@Immutable
data class HistoryUiState(
    val today: LocalDate,
    val days: ImmutableList<HistoryDay>,
    val ounces: Boolean = false,
    val glassMl: Int = 250,
    val edit: EditDrinkState? = null,
    val undoMl: Int? = null
)

sealed interface HistoryIntent {
    data class OpenDrink(val id: Long) : HistoryIntent

    data class Delete(val id: Long) : HistoryIntent

    data object Undo : HistoryIntent

    data class LogGlass(val ml: Int) : HistoryIntent

    data class SetAmount(val ml: Int) : HistoryIntent

    data object PickTime : HistoryIntent

    data object PickDay : HistoryIntent

    data object Save : HistoryIntent

    data object DeleteEdited : HistoryIntent

    data object CloseEdit : HistoryIntent
}

object HistorySamples {
    private val today = LocalDate.of(2026, 11, 29)

    val typical = HistoryUiState(
        today = today,
        days = persistentListOf(
            HistoryDay(
                today,
                1250,
                2000,
                persistentListOf(
                    TimelineItem.Missed(16, LocalTime.of(13, 20)),
                    TimelineItem.Drink(15, LocalTime.of(12, 40), 420, fromReminder = false),
                    TimelineItem.Drink(14, LocalTime.of(11, 0), 250, fromReminder = true),
                    TimelineItem.Snoozed(13, LocalTime.of(10, 50), 10),
                    TimelineItem.Drink(12, LocalTime.of(9, 15), 330, fromReminder = false),
                    TimelineItem.Drink(11, LocalTime.of(8, 10), 250, fromReminder = true)
                )
            ),
            HistoryDay(
                today.minusDays(1),
                2200,
                2000,
                persistentListOf(
                    TimelineItem.Drink(10, LocalTime.of(21, 5), 300, fromReminder = false),
                    TimelineItem.Drink(9, LocalTime.of(18, 30), 500, fromReminder = true),
                    TimelineItem.Drink(8, LocalTime.of(15, 10), 400, fromReminder = true),
                    TimelineItem.Drink(7, LocalTime.of(12, 0), 500, fromReminder = false),
                    TimelineItem.Drink(6, LocalTime.of(8, 40), 500, fromReminder = true)
                )
            )
        )
    )

    val editing = typical.copy(edit = EditDrinkState(12, 330, LocalTime.of(9, 15), today, fromReminder = false))

    val empty = HistoryUiState(today = today, days = persistentListOf())
}
