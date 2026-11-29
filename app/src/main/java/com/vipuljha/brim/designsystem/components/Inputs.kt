package com.vipuljha.brim.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.brimShadow
import com.vipuljha.brim.designsystem.theme.tabular
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged

/** 50–1,000 ml slider snapping to 50 ml (DESIGN.md §3.9). */
@Composable
fun AmountSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    label: String,
    minLabel: String,
    maxLabel: String,
    modifier: Modifier = Modifier,
    min: Int = 50,
    max: Int = 1000,
    step: Int = 50
) {
    val colors = BrimTheme.colors
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    fun set(next: Int) {
        if (next != current) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            change(next)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo =
                        ProgressBarRangeInfo(value.toFloat(), min.toFloat()..max.toFloat(), (max - min) / step - 1)
                    setProgress { target ->
                        set(snapToStep(target, step, min, max))
                        true
                    }
                }
                .pointerInput(min, max, step, rtl) {
                    detectTapGestures { set(sliderValue(it.x, size.width, rtl, min, max, step)) }
                }
                .pointerInput(min, max, step, rtl) {
                    detectHorizontalDragGestures { change, _ ->
                        set(sliderValue(change.position.x, size.width, rtl, min, max, step))
                    }
                }
        ) {
            val fraction = (value - min).toFloat() / (max - min)
            Box(
                Modifier
                    .align(
                        Alignment.CenterStart
                    )
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(BrimShapes.full)
                    .background(colors.track)
            )
            Box(
                Modifier
                    .align(
                        Alignment.CenterStart
                    )
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(BrimShapes.full)
                    .background(colors.accent)
            )
            Box(
                Modifier
                    .offset(x = (maxWidth - 28.dp) * fraction)
                    .size(28.dp)
                    .brimShadow(BrimShapes.full, BrimElevation.segment(colors))
                    .clip(BrimShapes.full)
                    .background(Color.White)
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BrimText(minLabel, BrimTheme.type.micro.copy(fontWeight = FontWeight.Normal), color = colors.ink2)
            BrimText(maxLabel, BrimTheme.type.micro.copy(fontWeight = FontWeight.Normal), color = colors.ink2)
        }
    }
}

/** Active-hours editor: two time buttons over a 24 h bar (DESIGN.md §3.10). */
@Composable
fun TimeRangeBar(
    startMinute: Int,
    endMinute: Int,
    startCaption: String,
    startText: String,
    endCaption: String,
    endText: String,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
    modifier: Modifier = Modifier,
    nowMinute: Int? = null,
    hourLabels: List<String> = listOf("00", "06", "12", "18", "24")
) {
    val colors = BrimTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeButton(startCaption, startText, onStartClick, Modifier.weight(1f))
            TimeButton(endCaption, endText, onEndClick, Modifier.weight(1f))
        }
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(BrimShapes.full)
                .background(colors.track)
                .clearAndSetSemantics {}
        ) {
            windowSegments(startMinute, endMinute).forEach { segment ->
                Box(
                    Modifier
                        .offset(x = maxWidth * segment.start)
                        .width(maxWidth * (segment.end - segment.start))
                        .fillMaxHeight()
                        .clip(BrimShapes.full)
                        .background(colors.accent)
                )
            }
            if (nowMinute != null) {
                Box(
                    Modifier
                        .offset(
                            x = maxWidth * (nowMinute / 1440f) - 1.dp
                        )
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(colors.ink)
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            hourLabels.forEach { BrimText(it, BrimTheme.type.tag, color = colors.ink2) }
        }
    }
}

@Composable
fun TimeButton(caption: String, time: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    Column(
        modifier
            .heightIn(min = 64.dp)
            .clip(BrimShapes.row)
            .background(colors.surface)
            .border(1.dp, colors.line, BrimShapes.row)
            .pressable(onClick = onClick, shape = BrimShapes.row, pressedScale = 0.97f)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        BrimText(caption, BrimTheme.type.micro, color = colors.ink2)
        BrimText(time, BrimTheme.type.title3, color = colors.ink)
    }
}

/** Hour and minute wheels with 5-minute steps; an AM/PM wheel appears on 12-hour phones (DESIGN.md §3.9b). */
@Composable
fun TimeWheel(
    hour: Int,
    minute: Int,
    is24Hour: Boolean,
    onChange: (hour: Int, minute: Int) -> Unit,
    hourLabel: String,
    minuteLabel: String,
    periodLabels: Pair<String, String>,
    modifier: Modifier = Modifier
) {
    val colors = BrimTheme.colors
    val minutes = minuteWheelValues()
    val minuteIndex = minutes.indexOfLast { it <= minute }.coerceAtLeast(0)
    val hours = hourWheelValues(is24Hour)
    val hourIndex = if (is24Hour) hour else hours.indexOf(hour % 12 + if (hour % 12 == 0) 12 else 0).coerceAtLeast(0)
    val pm = hour >= 12
    Box(
        modifier
            .fillMaxWidth()
            .height(WHEEL_ITEM * 5)
            .clip(BrimShapes.card)
            .background(colors.surface)
            .border(1.dp, colors.line, BrimShapes.card)
    ) {
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(WHEEL_ITEM + 6.dp)
                .clip(BrimShapes.l)
                .background(colors.accentSoft)
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Wheel(
                values = hours.map { if (is24Hour) "%02d".format(it) else "$it" },
                selectedIndex = hourIndex,
                label = hourLabel,
                modifier = Modifier.weight(1f),
                onSelect = { index ->
                    val picked = hours[index]
                    val hour24 = if (is24Hour) picked else (picked % 12) + if (pm) 12 else 0
                    onChange(hour24, minutes[minuteIndex])
                }
            )
            BrimText(
                ":",
                BrimTheme.type.title1,
                color = colors.accentText,
                modifier = Modifier.width(24.dp),
                textAlign = TextAlign.Center
            )
            Wheel(
                values = minutes.map { "%02d".format(it) },
                selectedIndex = minuteIndex,
                label = minuteLabel,
                modifier = Modifier.weight(1f),
                onSelect = { index -> onChange(hour, minutes[index]) }
            )
            if (!is24Hour) {
                Wheel(
                    values = listOf(periodLabels.first, periodLabels.second),
                    selectedIndex = if (pm) 1 else 0,
                    label = "${periodLabels.first} ${periodLabels.second}",
                    modifier = Modifier.weight(0.8f),
                    onSelect = { index -> onChange(hour % 12 + if (index == 1) 12 else 0, minute) }
                )
            }
        }
    }
}

private val WHEEL_ITEM = 46.dp

@Composable
private fun Wheel(
    values: List<String>,
    selectedIndex: Int,
    label: String,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = BrimTheme.colors
    val haptics = LocalHapticFeedback.current
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val fling = rememberSnapFlingBehavior(state)
    val itemPx = with(LocalDensity.current) { WHEEL_ITEM.toPx() }
    val center by remember {
        derivedStateOf {
            val index = state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > itemPx / 2) 1 else 0
            index.coerceIn(0, values.lastIndex)
        }
    }
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(state) {
        snapshotFlow {
            center
        }.distinctUntilChanged().collect { haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
    }
    LaunchedEffect(state) {
        // Only a scroll the user made counts; opening the wheel must not change the value.
        var scrolled = false
        snapshotFlow { state.isScrollInProgress }.collect { scrolling ->
            if (scrolling) {
                scrolled = true
            } else if (scrolled) {
                select(center)
            }
        }
    }
    LaunchedEffect(selectedIndex) {
        if (!state.isScrollInProgress && center != selectedIndex) state.animateScrollToItem(selectedIndex)
    }
    LazyColumn(
        state = state,
        flingBehavior = fling,
        contentPadding = PaddingValues(vertical = WHEEL_ITEM * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .height(WHEEL_ITEM * 5)
            .semantics {
                contentDescription = label
                stateDescription = values[selectedIndex]
                customActions = listOf(
                    CustomAccessibilityAction("+") {
                        if (selectedIndex <
                            values.lastIndex
                        ) {
                            select(selectedIndex + 1)
                        }
                        true
                    },
                    CustomAccessibilityAction("−") {
                        if (selectedIndex > 0) select(selectedIndex - 1)
                        true
                    }
                )
            }
    ) {
        items(values.size) { index ->
            val distance = abs(index - center)
            Box(
                Modifier
                    .height(WHEEL_ITEM)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BrimText(
                    values[index],
                    BrimTheme.type.title3.tabular().copy(
                        fontSize = when (distance) {
                            0 -> 34.sp
                            1 -> 24.sp
                            else -> 20.sp
                        },
                        fontWeight = FontWeight(if (distance == 0) 650 else 500)
                    ),
                    color = if (distance == 0) colors.ink else colors.ink2,
                    modifier = Modifier.alpha(
                        when (distance) {
                            0 -> 1f
                            1 -> 0.7f
                            else -> 0.35f
                        }
                    )
                )
            }
        }
    }
}

/** The value under a touch at [x]; the track runs right to left in RTL layouts. */
private fun sliderValue(x: Float, width: Int, rtl: Boolean, min: Int, max: Int, step: Int): Int {
    val fraction = ((if (rtl) width - x else x) / width).coerceIn(0f, 1f)
    return snapToStep(min + fraction * (max - min), step, min, max)
}
