package com.vipuljha.brim.feature.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.Badge
import com.vipuljha.brim.designsystem.components.BadgeTone
import com.vipuljha.brim.designsystem.components.BrimIcon
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.BrimTextButton
import com.vipuljha.brim.designsystem.components.GlassButton
import com.vipuljha.brim.designsystem.components.GlassCard
import com.vipuljha.brim.designsystem.components.GlassLevel
import com.vipuljha.brim.designsystem.components.LocalNavigationPadding
import com.vipuljha.brim.designsystem.components.PrimaryButton
import com.vipuljha.brim.designsystem.components.ScreenColumn
import com.vipuljha.brim.designsystem.components.ScreenLazyColumn
import com.vipuljha.brim.designsystem.components.ScreenTitle
import com.vipuljha.brim.designsystem.components.SlicePosition
import com.vipuljha.brim.designsystem.components.Stepper
import com.vipuljha.brim.designsystem.components.UndoToast
import com.vipuljha.brim.designsystem.components.glassCardSlice
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.components.screenItem
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.SwipeToDelete
import com.vipuljha.brim.ui.TimelineDivider
import com.vipuljha.brim.ui.TimelineItem
import com.vipuljha.brim.ui.TimelineRow
import com.vipuljha.brim.ui.amountText
import com.vipuljha.brim.ui.dayHeaderText
import com.vipuljha.brim.ui.timeText
import com.vipuljha.brim.ui.unitLabel
import com.vipuljha.brim.ui.volumeText
import java.time.LocalDate

@Composable
fun HistoryScreen(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        if (state.days.isEmpty()) {
            EmptyHistory(state, onIntent)
        } else if (wide) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(580.dp)) { HistoryList(state, onIntent, wide = true) }
                EditPanel(state, onIntent, Modifier.weight(1f))
            }
        } else {
            HistoryList(state, onIntent, wide = false)
        }
        val nav = LocalNavigationPadding.current
        AnimatedVisibility(
            visible = state.undoMl != null,
            modifier = Modifier
                .align(
                    Alignment.BottomCenter
                )
                .padding(nav)
                .padding(20.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            enter =
                slideInVertically(BrimTheme.motion.spatial.spec()) { it / 3 } + fadeIn(BrimTheme.motion.effects.spec()),
            exit =
                slideOutVertically(BrimTheme.motion.spatial.spec()) { it / 3 } +
                    fadeOut(BrimTheme.motion.effects.spec())
        ) {
            UndoToast(
                stringResource(R.string.history_deleted, volumeText(state.undoMl ?: 0, state.ounces)),
                stringResource(R.string.action_undo),
                { onIntent(HistoryIntent.Undo) }
            )
        }
    }
}

@Composable
private fun HistoryList(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit, wide: Boolean) {
    val maxWidth = if (wide) 540.dp else 640.dp
    val rows = remember(state.days) { historyRows(state.days) }
    // One lazy item per row, so months of history neither compose at once nor a day at a time.
    ScreenLazyColumn(spacing = 0.dp, maxWidth = maxWidth) {
        item(key = "title", contentType = "title") {
            ScreenTitle(
                stringResource(R.string.history_title),
                modifier = Modifier.screenItem(maxWidth),
                subtitle = stringResource(if (wide) R.string.history_hint_wide else R.string.history_hint)
            )
        }
        items(rows, key = { it.key }, contentType = { it::class }) { row ->
            val modifier = Modifier.screenItem(maxWidth)
            when (row) {
                is HistoryRow.Header -> DayHeader(row.day, state, modifier.padding(top = 20.dp, bottom = 8.dp))
                is HistoryRow.Item -> DayItem(row, state, onIntent, wide, modifier)
            }
        }
    }
}

private sealed interface HistoryRow {
    val key: String

    data class Header(val day: HistoryDay) : HistoryRow {
        override val key = "day-${day.date.toEpochDay()}"
    }

    data class Item(val day: HistoryDay, val item: TimelineItem, val position: SlicePosition) : HistoryRow {
        override val key = "${item::class.simpleName}-${item.id}"
    }
}

private fun historyRows(days: List<HistoryDay>): List<HistoryRow> = days.flatMap { day ->
    listOf(HistoryRow.Header(day)) + day.items.mapIndexed { index, item ->
        val position = when {
            day.items.size == 1 -> SlicePosition.Only
            index == 0 -> SlicePosition.First
            index == day.items.lastIndex -> SlicePosition.Last
            else -> SlicePosition.Middle
        }
        HistoryRow.Item(day, item, position)
    }
}

@Composable
private fun DayHeader(day: HistoryDay, state: HistoryUiState, modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            BrimText(
                dayLabel(day.date, state.today),
                BrimTheme.type.option,
                modifier = Modifier.semantics { heading() }
            )
            BrimText(
                stringResource(
                    R.string.history_total,
                    volumeText(day.totalMl, state.ounces),
                    volumeText(day.goalMl, state.ounces)
                ),
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = BrimTheme.colors.ink2
            )
        }
        if (day.goalMet) {
            Badge(stringResource(R.string.history_goal_met), tone = BadgeTone.Good)
        } else {
            Badge("${day.percent}%")
        }
    }
}

@Composable
private fun DayItem(
    row: HistoryRow.Item,
    state: HistoryUiState,
    onIntent: (HistoryIntent) -> Unit,
    wide: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = BrimTheme.colors
    Column(modifier.glassCardSlice(row.position, colors.glass, colors.edge)) {
        if (row.position == SlicePosition.Middle || row.position == SlicePosition.Last) TimelineDivider()
        val item = row.item
        if (item is TimelineItem.Drink) {
            SwipeToDelete(stringResource(R.string.history_delete), onDelete = {
                onIntent(HistoryIntent.Delete(item.id))
            }) {
                TimelineRow(
                    item,
                    state.ounces,
                    selected = wide && state.edit?.id == item.id,
                    showChevron = wide,
                    onClick = { onIntent(HistoryIntent.OpenDrink(item.id)) }
                )
            }
        } else {
            TimelineRow(item, state.ounces)
        }
    }
}

@Composable
fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.history_today)
    today.minusDays(1) -> stringResource(R.string.history_yesterday)
    else -> dayHeaderText(date)
}

@Composable
private fun EmptyHistory(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit) {
    ScreenColumn {
        ScreenTitle(stringResource(R.string.history_title))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 80.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EmptyGlass()
            BrimText(
                stringResource(R.string.history_empty_title),
                BrimTheme.type.headline,
                textAlign = TextAlign.Center
            )
            BrimText(
                stringResource(R.string.history_empty_body),
                BrimTheme.type.body,
                color = BrimTheme.colors.ink2,
                textAlign = TextAlign.Center
            )
            GlassButton(
                stringResource(R.string.history_log, volumeText(state.glassMl, state.ounces)),
                onClick = { onIntent(HistoryIntent.LogGlass(state.glassMl)) },
                icon = BrimIcons.Plus,
                height = 48.dp,
                textStyle = BrimTheme.type.bodyStrong
            )
        }
    }
}

/** The frosted glass with a little water from the empty-state design. */
@Composable
private fun EmptyGlass() {
    val colors = BrimTheme.colors
    Canvas(Modifier.size(width = 132.dp, height = 150.dp)) {
        val s = size.width / 132f
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        val glass = Path().apply {
            moveTo(24 * s, 18 * s)
            lineTo(108 * s, 18 * s)
            lineTo(99 * s, 132 * s)
            quadraticTo(98 * s, 140 * s, 90 * s, 140 * s)
            lineTo(42 * s, 140 * s)
            quadraticTo(34 * s, 140 * s, 33 * s, 132 * s)
            close()
        }
        drawOval(colors.fill, topLeft = p(22f, 139f), size = androidx.compose.ui.geometry.Size(88 * s, 10 * s))
        drawPath(glass, colors.glass)
        clipPath(glass) {
            val water = Path().apply {
                moveTo(20 * s, 122 * s)
                cubicTo(40 * s, 117 * s, 58 * s, 117 * s, 74 * s, 121 * s)
                cubicTo(90 * s, 125 * s, 100 * s, 126 * s, 112 * s, 120 * s)
                lineTo(112 * s, 150 * s)
                lineTo(20 * s, 150 * s)
                close()
            }
            drawPath(
                water,
                Brush.verticalGradient(
                    listOf(colors.water1, colors.water2),
                    startY = 117 * s,
                    endY =
                        150 * s
                ),
                alpha = 0.9f
            )
        }
        drawPath(glass, colors.outline, style = Stroke(2 * s, join = StrokeJoin.Round))
        drawLine(Color.White.copy(alpha = 0.7f), p(36f, 28f), p(41f, 120f), strokeWidth = 4 * s, cap = StrokeCap.Round)
    }
}

@Composable
private fun EditPanel(state: HistoryUiState, onIntent: (HistoryIntent) -> Unit, modifier: Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .padding(top = 56.dp, end = 32.dp, bottom = 24.dp)
    ) {
        val edit = state.edit
        if (edit == null) {
            BrimText(
                stringResource(R.string.history_select_hint),
                BrimTheme.type.body,
                color = BrimTheme.colors.ink2,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val source =
                stringResource(
                    if (edit.fromReminder) R.string.timeline_from_reminder else R.string.timeline_added_by_you
                )
            GlassCard(
                Modifier.fillMaxWidth(),
                shape = BrimShapes.hero,
                level = GlassLevel.Strong,
                padding = PaddingValues(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BrimText(
                            stringResource(R.string.edit_title),
                            BrimTheme.type.headline,
                            modifier = Modifier.semantics {
                                heading()
                            }
                        )
                        BrimText(
                            stringResource(
                                R.string.edit_subtitle,
                                dayLabel(edit.date, state.today),
                                timeText(edit.time),
                                source
                            ),
                            BrimTheme.type.callout,
                            color = BrimTheme.colors.ink2
                        )
                    }
                    EditDrinkContent(edit, state.today, state.ounces, onIntent, sideBySideButtons = true)
                }
            }
        }
    }
}

/** The body of the Edit drink sheet and tablet panel (DESIGN.md §8.14). */
@Composable
fun ColumnScope.EditDrinkContent(
    edit: EditDrinkState,
    today: LocalDate,
    ounces: Boolean,
    onIntent: (HistoryIntent) -> Unit,
    sideBySideButtons: Boolean = false
) {
    val colors = BrimTheme.colors
    val step = volumeText(50, ounces)
    Stepper(
        value = edit.amountMl,
        valueText = amountText(edit.amountMl, ounces),
        unit = unitLabel(ounces),
        onValueChange = { onIntent(HistoryIntent.SetAmount(it)) },
        step = 50,
        min = 50,
        max = 2000,
        decreaseLabel = stringResource(R.string.amount_less, step),
        increaseLabel = stringResource(R.string.amount_more, step)
    )
    Column(
        Modifier
            .clip(BrimShapes.row)
            .background(colors.surface)
            .border(1.dp, colors.line, BrimShapes.row)
    ) {
        ValueRow(stringResource(R.string.edit_time), timeText(edit.time)) { onIntent(HistoryIntent.PickTime) }
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.divider)
        )
        ValueRow(stringResource(R.string.edit_day), dayLabel(edit.date, today)) { onIntent(HistoryIntent.PickDay) }
    }
    if (sideBySideButtons) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DeleteButton(Modifier.weight(1f)) { onIntent(HistoryIntent.DeleteEdited) }
            PrimaryButton(stringResource(R.string.action_save), {
                onIntent(HistoryIntent.Save)
            }, Modifier.weight(1f), enabled = edit.changed)
        }
    } else {
        PrimaryButton(stringResource(R.string.action_save), {
            onIntent(HistoryIntent.Save)
        }, Modifier.fillMaxWidth(), enabled = edit.changed)
        BrimTextButton(
            stringResource(R.string.edit_delete),
            onClick = { onIntent(HistoryIntent.DeleteEdited) },
            color = colors.danger,
            icon = BrimIcons.Trash,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun DeleteButton(modifier: Modifier, onClick: () -> Unit) {
    val colors = BrimTheme.colors
    Row(
        modifier
            .heightIn(min = 56.dp)
            .clip(BrimShapes.full)
            .background(colors.fill)
            .pressable(onClick = onClick, shape = BrimShapes.full, pressedScale = 0.96f),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrimIcon(BrimIcons.Trash, null, size = 18.dp, tint = colors.danger)
        BrimText(stringResource(R.string.edit_delete), BrimTheme.type.bodyStrong, color = colors.danger)
    }
}

@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    val colors = BrimTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressable(onClick = onClick, shape = BrimShapes.row, pressedScale = 0.99f)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BrimText(label, BrimTheme.type.body.copy(fontWeight = FontWeight(550)), modifier = Modifier.weight(1f))
        BrimText(value, BrimTheme.type.body, color = colors.ink2)
        BrimIcon(BrimIcons.Chevron, null, size = 16.dp, tint = colors.ink2)
    }
}
