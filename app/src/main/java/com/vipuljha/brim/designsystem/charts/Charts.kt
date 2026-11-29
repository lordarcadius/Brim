package com.vipuljha.brim.designsystem.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One bar; [value] null means no data yet (an empty slot). */
@Immutable
data class BarDatum(val label: String, val value: Float?, val description: String, val emphasized: Boolean = false)

/**
 * Bars with a dashed goal line (DESIGN.md §3.22). Bars under the goal show at 45%.
 * Press and drag to scrub; [onSelect] reports the bar under the finger.
 */
@Composable
fun BarChart(
    bars: List<BarDatum>,
    goal: Float,
    max: Float,
    goalLabel: String,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onSelect: (Int) -> Unit = {},
    height: Dp = 170.dp,
    gap: Dp = 12.dp
) {
    val colors = BrimTheme.colors
    val motion = BrimTheme.motion
    val reduced = BrimTheme.reducedMotion
    val haptics = LocalHapticFeedback.current
    val select by rememberUpdatedState(onSelect)
    val grow = remember(bars.size) { List(bars.size) { Animatable(if (reduced) 1f else 0f) } }
    val heights = remember(bars.size) { List(bars.size) { Animatable(0f) } }
    LaunchedEffect(bars) {
        bars.forEachIndexed { index, bar ->
            val target = (bar.value ?: 0f) / max
            launch {
                if (reduced) {
                    heights[index].snapTo(target)
                    grow[index].snapTo(1f)
                } else {
                    heights[index].animateTo(target, motion.spatial.spec())
                }
            }
            if (!reduced && grow[index].value < 1f) {
                launch {
                    delay(index * 30L)
                    grow[index].animateTo(1f, motion.spatial.spec())
                }
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .semantics { contentDescription = bars.joinToString(". ") { it.description } }
                .pointerInput(bars.size) {
                    fun indexAt(x: Float) = ((x / size.width) * bars.size).toInt().coerceIn(0, bars.lastIndex)
                    detectTapGestures { select(indexAt(it.x)) }
                }
                .pointerInput(bars.size) {
                    fun indexAt(x: Float) = ((x / size.width) * bars.size).toInt().coerceIn(0, bars.lastIndex)
                    var last = -1
                    detectHorizontalDragGestures { change, _ ->
                        val index = indexAt(change.position.x)
                        if (index != last) {
                            last = index
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            select(index)
                        }
                    }
                }
        ) {
            Canvas(Modifier.matchParentSize()) {
                val slot = size.width / bars.size
                val barWidth = slot - gap.toPx()
                val radius = 10.dp.toPx()
                bars.forEachIndexed { index, bar ->
                    val left = index * slot + gap.toPx() / 2f
                    if (bar.value == null) return@forEachIndexed
                    val h = (heights[index].value * grow[index].value).coerceAtLeast(0f) * size.height
                    val alpha = when {
                        selectedIndex == index -> 1f
                        bar.value >= goal -> 1f
                        else -> 0.45f
                    }
                    drawRoundRect(
                        color = colors.accent.copy(alpha = alpha),
                        topLeft = Offset(left, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(minOf(radius, h / 2f))
                    )
                    if (selectedIndex == index) {
                        drawRoundRect(
                            color = colors.accentText,
                            topLeft = Offset(left - 3.dp.toPx(), size.height - h - 3.dp.toPx()),
                            size = Size(barWidth + 6.dp.toPx(), h + 3.dp.toPx()),
                            cornerRadius = CornerRadius(radius + 3.dp.toPx()),
                            style = Stroke(2.dp.toPx())
                        )
                    }
                }
                val goalY = size.height - (goal / max) * size.height
                drawLine(
                    color = colors.outline,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                )
            }
            // Centred on the goal line in an opaque pill, so it stays readable where a bar reaches it.
            BrimText(
                goalLabel,
                BrimTheme.type.tag,
                color = colors.ink2,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val lineY = height.toPx() * (1f - goal / max)
                        val y = (lineY - placeable.height / 2f).roundToInt()
                            .coerceIn(0, (height.toPx() - placeable.height).roundToInt().coerceAtLeast(0))
                        layout(placeable.width, placeable.height) { placeable.place(0, y) }
                    }
                    .background(colors.surface, BrimShapes.full)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .clearAndSetSemantics {}
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {}
        ) {
            bars.forEachIndexed { index, bar ->
                BrimText(
                    bar.label,
                    BrimTheme.type.tag,
                    color = when {
                        index == selectedIndex || bar.emphasized -> colors.ink
                        bar.value == null -> colors.outlineStrong
                        else -> colors.ink2
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Immutable
data class HeatCell(
    val day: Int?,
    val step: Int,
    val goalMet: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val description: String
)

/** Month grid shaded by share of goal (DESIGN.md §3.23). */
@Composable
fun MonthHeatmap(cells: List<HeatCell>, weekdayLabels: List<String>, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weekdayLabels.forEach {
                BrimText(
                    it,
                    BrimTheme.type.tag,
                    color = colors.ink2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { cell ->
                    val fill = when {
                        cell.day == null || cell.isFuture -> Color.Transparent
                        cell.goalMet -> colors.button
                        cell.step == 3 -> colors.heat3
                        cell.step == 2 -> colors.heat2
                        cell.step == 1 -> colors.heat1
                        else -> colors.fill
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .then(
                                if (cell.isToday) {
                                    Modifier
                                        .border(
                                            2.dp,
                                            colors.accentText,
                                            BrimShapes.m
                                        )
                                        .padding(3.dp)
                                } else {
                                    Modifier
                                }
                            )
                            .clip(BrimShapes.m)
                            .background(fill)
                            .then(
                                if (cell.isFuture &&
                                    cell.day != null
                                ) {
                                    Modifier.border(1.dp, colors.outline, BrimShapes.m)
                                } else {
                                    Modifier
                                }
                            )
                            .semantics { contentDescription = cell.description },
                        contentAlignment = Alignment.Center
                    ) {
                        if (cell.day != null) {
                            BrimText(
                                cell.day.toString(),
                                BrimTheme.type.micro.copy(fontWeight = FontWeight(600)),
                                color = when {
                                    cell.goalMet -> colors.onAccent
                                    cell.isFuture -> colors.outlineStrong
                                    else -> colors.ink
                                },
                                modifier = Modifier.clearAndSetSemantics {}
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeatLegend(lessLabel: String, moreLabel: String, metLabel: String, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            BrimText(lessLabel, BrimTheme.type.micro.copy(fontWeight = FontWeight.Normal), color = colors.ink2)
            listOf(colors.heat1, colors.heat2, colors.heat3).forEach {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(BrimShapes.xs)
                        .background(it)
                )
            }
            BrimText(moreLabel, BrimTheme.type.micro.copy(fontWeight = FontWeight.Normal), color = colors.ink2)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(14.dp)
                    .clip(BrimShapes.xs)
                    .background(colors.button)
            )
            BrimText(metLabel, BrimTheme.type.micro.copy(fontWeight = FontWeight.Normal), color = colors.ink2)
        }
    }
}

/** Smooth area chart of drinks by hour (DESIGN.md §3.24). It draws in from the left. */
@Composable
fun HourChart(
    values: List<Float>,
    axisLabels: List<String>,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 110.dp
) {
    val colors = BrimTheme.colors
    val reduced = BrimTheme.reducedMotion
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    val effects = BrimTheme.motion.effectsSlow
    LaunchedEffect(values) { if (!reduced) progress.animateTo(1f, effects.spec()) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .semantics { contentDescription = description }
        ) {
            if (values.size < 2) return@Canvas
            val top = values.max().coerceAtLeast(1f)
            val step = size.width / (values.size - 1)
            val points = values.mapIndexed { i, v -> Offset(i * step, size.height - (v / top) * size.height * 0.9f) }
            val line = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    val p0 = points[i - 1]
                    val p1 = points[i]
                    val mid = (p0.x + p1.x) / 2f
                    cubicTo(mid, p0.y, mid, p1.y, p1.x, p1.y)
                }
            }
            val area = Path().apply {
                addPath(line)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            clipRect(right = size.width * progress.value) {
                drawPath(
                    area,
                    Brush.verticalGradient(listOf(colors.accent.copy(alpha = 0.22f), colors.accent.copy(alpha = 0.02f)))
                )
                drawPath(line, colors.accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            axisLabels.forEach { BrimText(it, BrimTheme.type.tag, color = colors.ink2) }
        }
    }
}

@Immutable
data class OutcomeSlice(val label: String, val count: Int)

/** One stacked bar: drank, snoozed, missed (DESIGN.md §3.25). */
@Composable
fun OutcomeBar(slices: List<OutcomeSlice>, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    val palette = listOf(colors.accent, colors.water1, colors.track)
    val total = slices.sumOf { it.count }.coerceAtLeast(1)
    val reduced = BrimTheme.reducedMotion
    val grow = remember { Animatable(if (reduced) 1f else 0f) }
    val spatial = BrimTheme.motion.spatial
    LaunchedEffect(slices) { if (!reduced) grow.animateTo(1f, spatial.spec()) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(BrimShapes.full)
                .clearAndSetSemantics {}
        ) {
            var x = 0f
            slices.forEachIndexed { index, slice ->
                val w = size.width * slice.count / total * grow.value
                drawRect(palette[index % palette.size], topLeft = Offset(x, 0f), size = Size(w, size.height))
                x += w
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            slices.forEachIndexed { index, slice ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.semantics(mergeDescendants = true) {}
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(BrimShapes.full)
                            .background(palette[index % palette.size])
                    )
                    BrimText(slice.label, BrimTheme.type.caption, color = colors.ink2)
                    BrimText(slice.count.toString(), BrimTheme.type.heading.copy(fontWeight = FontWeight(650)))
                }
            }
        }
    }
}
