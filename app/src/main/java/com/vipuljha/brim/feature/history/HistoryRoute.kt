package com.vipuljha.brim.feature.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimModalSheet
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.rememberHaptics
import com.vipuljha.brim.ui.TimePickerContent
import com.vipuljha.brim.ui.mvi.CollectEffects
import com.vipuljha.brim.ui.shortDateText
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay

@Composable
fun HistoryRoute(viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pickTime by rememberSaveable { mutableStateOf<LocalTime?>(null) }
    var pickDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HistoryEffect.PickTime -> pickTime = effect.current
            is HistoryEffect.PickDay -> pickDay = effect.current
        }
    }
    val haptics = rememberHaptics()
    val onIntent: (HistoryIntent) -> Unit = { intent ->
        when (intent) {
            is HistoryIntent.LogGlass, is HistoryIntent.Delete, HistoryIntent.DeleteEdited -> haptics.confirm()
            HistoryIntent.Undo -> haptics.tick()
            else -> Unit
        }
        viewModel.onIntent(intent)
    }
    val current = state ?: return Box(Modifier.fillMaxSize())
    LaunchedEffect(current.undoMl) {
        if (current.undoMl != null) {
            delay(5_000)
            viewModel.dismissUndo()
        }
    }

    HistoryScreen(current, onIntent)

    val density = LocalDensity.current
    val wide = with(density) { LocalWindowInfo.current.containerSize.width.toDp() } >= 840.dp
    val edit = current.edit
    if (edit != null && !wide) {
        BrimModalSheet(
            onDismiss = { viewModel.onIntent(HistoryIntent.CloseEdit) },
            title = stringResource(R.string.edit_title),
            closeLabel = stringResource(R.string.action_close)
        ) { _ ->
            EditDrinkContent(edit, current.today, current.ounces, onIntent)
        }
    }
    pickTime?.let { initial ->
        var time by rememberSaveable(initial) { mutableStateOf(initial) }
        BrimModalSheet(onDismiss = {
            pickTime = null
        }, title = stringResource(R.string.edit_time), closeLabel = stringResource(R.string.action_close)) { dismiss ->
            TimePickerContent(time, emptyList(), { time = it }, {
                viewModel.setTime(time)
                dismiss()
            })
        }
    }
    pickDay?.let { initial ->
        BrimModalSheet(onDismiss = {
            pickDay = null
        }, title = stringResource(R.string.edit_day), closeLabel = stringResource(R.string.action_close)) { dismiss ->
            val days = (0L..6L).map { current.today.minusDays(it) }
            ChipGroup(
                options = days.map {
                    ChipOption(
                        it,
                        if (it ==
                            current.today
                        ) {
                            stringResource(R.string.history_today)
                        } else if (it ==
                            current.today.minusDays(1)
                        ) {
                            stringResource(R.string.history_yesterday)
                        } else {
                            shortDateText(it)
                        }
                    )
                },
                selected = initial,
                onSelect = {
                    viewModel.setDate(it)
                    dismiss()
                },
                columns = 2
            )
        }
    }
}
