package com.vipuljha.brim.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.rememberHaptics
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.brimShadow
import java.time.DayOfWeek
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

@Immutable
data class ChipOption<T>(val value: T, val label: String)

enum class ChipStyle {
    /** Selected chip gets a soft accent fill (DESIGN.md §3.4). */
    Soft,

    /** Selected chip gets the solid button color; used inside sheets. */
    Solid
}

/** Single-select chips laid out in equal columns that wrap at large font sizes. */
@Composable
fun <T> ChipGroup(
    options: List<ChipOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = options.size,
    style: ChipStyle = ChipStyle.Soft,
    height: Dp = 40.dp,
    spacing: Dp = 8.dp
) {
    val bigText = LocalDensity.current.fontScale >= 1.5f
    val perRow = if (bigText) ((columns + 1) / 2).coerceAtLeast(1) else columns.coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        options.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { option ->
                    SelectChip(
                        label = option.label,
                        selected = option.value == selected,
                        onClick = { onSelect(option.value) },
                        modifier = Modifier.weight(1f),
                        style = style,
                        height = height
                    )
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun SelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ChipStyle = ChipStyle.Soft,
    height: Dp = 40.dp
) {
    val colors = BrimTheme.colors
    val motion = BrimTheme.motion
    val haptics = rememberHaptics()
    val fill by animateColorAsState(
        when {
            !selected && style == ChipStyle.Solid -> colors.surface
            !selected -> colors.glass
            style == ChipStyle.Solid -> colors.button
            else -> colors.accentSoft
        },
        motion.effects.spec(),
        label = "chipFill"
    )
    val textColor by animateColorAsState(
        when {
            !selected -> colors.ink
            style == ChipStyle.Solid -> colors.onAccent
            else -> colors.accentText
        },
        motion.effects.spec(),
        label = "chipText"
    )
    val chipBorder = if (style == ChipStyle.Solid) colors.line else colors.edge
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = height)
            .pressFeedback(interaction, BrimShapes.full, 0.95f)
            .clip(BrimShapes.full)
            .background(fill)
            .then(if (selected) Modifier else Modifier.border(1.dp, chipBorder, BrimShapes.full))
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = {
                    if (!selected) haptics.tick()
                    onClick()
                }
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val type = BrimTheme.type.label
        BrimText(
            label,
            if (selected) type.copy(fontWeight = FontWeight(650)) else type,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

/** Segmented control with a sliding selected segment (DESIGN.md §3.5, S5). */
@Composable
fun <T> SegmentedControl(
    options: List<ChipOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    segmentHeight: Dp = 40.dp
) {
    val colors = BrimTheme.colors
    val haptics = rememberHaptics()
    val selectedIndex = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        selectedIndex.toFloat(),
        if (BrimTheme.reducedMotion) BrimTheme.motion.effectsFast.spec() else BrimTheme.motion.spatial.spec(),
        label = "segment"
    )
    BoxWithConstraints(
        modifier
            .clip(BrimShapes.full)
            .background(colors.glass)
            .border(1.dp, colors.edge, BrimShapes.full)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        Box(
            Modifier
                .offset { IntOffset((segmentWidth * animatedIndex).roundToPx(), 0) }
                .width(segmentWidth)
                .heightIn(min = segmentHeight)
                .height(segmentHeight)
                .brimShadow(BrimShapes.full, BrimElevation.segment(colors))
                .clip(BrimShapes.full)
                .background(colors.surface)
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = segmentHeight)
                        .clip(BrimShapes.full)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = {
                            if (!isSelected) haptics.tick()
                            onSelect(option.value)
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    BrimText(
                        option.label,
                        BrimTheme.type.label.copy(fontWeight = FontWeight(if (isSelected) 650 else 500)),
                        color = if (isSelected) colors.ink else colors.ink2,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** 48 × 28 dp switch (DESIGN.md §3.6). Use [SwitchRow] so the whole row toggles. */
@Composable
fun BrimSwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    val motion = BrimTheme.motion
    val track by animateColorAsState(
        if (checked) colors.accent else colors.switchOff,
        motion.effects.spec(),
        label = "track"
    )
    val thumbX by animateDpAsState(
        if (checked) 22.dp else 2.dp,
        if (BrimTheme.reducedMotion) motion.effectsFast.spec() else motion.spatialFast.spec(),
        label = "thumb"
    )
    Box(
        modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(BrimShapes.full)
            .background(track)
    ) {
        Box(
            Modifier
                .offset { IntOffset(thumbX.roundToPx(), 2.dp.roundToPx()) }
                .size(24.dp)
                .brimShadow(BrimShapes.full, BrimElevation.segment(colors))
                .clip(BrimShapes.full)
                .background(androidx.compose.ui.graphics.Color.White)
        )
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true
) {
    val haptics = rememberHaptics()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptics.toggle(it)
                    onCheckedChange(it)
                }
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BrimText(title, BrimTheme.type.rowTitle)
            if (subtitle != null) BrimText(subtitle, BrimTheme.type.callout, color = BrimTheme.colors.ink2)
        }
        BrimSwitch(checked)
    }
}

/** Seven round day toggles, Monday first. TalkBack reads full day names (DESIGN.md §3.7). */
@Composable
fun DayToggles(
    selected: Set<DayOfWeek>,
    onToggle: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault()
) {
    val colors = BrimTheme.colors
    val haptics = rememberHaptics()
    Row(modifier.fillMaxWidth()) {
        DayOfWeek.entries.forEach { day ->
            val on = day in selected
            val fill by animateColorAsState(
                if (on) colors.accent else colors.glass,
                BrimTheme.motion.effects.spec(),
                label = "day"
            )
            val interaction = remember { MutableInteractionSource() }
            // The whole slot takes touches; the circle shrinks below 44 dp only on the narrowest phones.
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .toggleable(
                        value = on,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Checkbox,
                        onValueChange = {
                            haptics.tick()
                            onToggle(day)
                        }
                    )
                    .semantics { contentDescription = day.getDisplayName(JavaTextStyle.FULL, locale) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .padding(horizontal = 2.dp)
                        .sizeIn(maxWidth = 44.dp, maxHeight = 44.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .pressFeedback(interaction, BrimShapes.full, 0.92f)
                        .clip(BrimShapes.full)
                        .background(fill)
                        .then(if (on) Modifier else Modifier.border(1.dp, colors.edge, BrimShapes.full)),
                    contentAlignment = Alignment.Center
                ) {
                    BrimText(
                        day.getDisplayName(JavaTextStyle.NARROW, locale),
                        BrimTheme.type.label.copy(fontWeight = FontWeight(650)),
                        color = if (on) colors.onAccent else colors.ink,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }
        }
    }
}

/** Thin progress-style track used under sliders and in tiles. */
@Composable
fun Track(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val colors = BrimTheme.colors
    Box(
        modifier
            .height(height)
            .fillMaxWidth()
            .clip(BrimShapes.full)
            .background(colors.track)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(BrimShapes.full)
                .background(colors.accent)
        )
    }
}
