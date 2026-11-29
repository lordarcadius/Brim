package com.vipuljha.brim.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import kotlinx.coroutines.delay

/** Big amount with − and + (DESIGN.md §3.8). Holding a button repeats after 400 ms. */
@Composable
fun Stepper(
    value: Int,
    valueText: String,
    unit: String,
    onValueChange: (Int) -> Unit,
    step: Int,
    min: Int,
    max: Int,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 56.dp
) {
    val current by rememberUpdatedState(value)
    val haptics = LocalHapticFeedback.current
    fun change(delta: Int) {
        val next = clampStep(current, delta, min, max)
        if (next != current) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onValueChange(next)
        }
    }
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        RepeatButton(BrimIcons.Minus, decreaseLabel, enabled = value > min, size = buttonSize) { change(-step) }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DigitCounter(valueText, BrimTheme.type.amount, Modifier.alignByBaseline())
            BrimText(
                unit,
                BrimTheme.type.headline.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(500)),
                color = BrimTheme.colors.ink2,
                modifier = Modifier.alignByBaseline()
            )
        }
        RepeatButton(BrimIcons.Plus, increaseLabel, enabled = value < max, size = buttonSize) { change(step) }
    }
}

@Composable
private fun RepeatButton(icon: ImageVector, label: String, enabled: Boolean, size: Dp, onStep: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val step by rememberUpdatedState(onStep)
    var repeated by remember { mutableStateOf(false) }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed, enabled) {
        if (pressed && enabled) {
            delay(400)
            while (true) {
                repeated = true
                step()
                delay(80)
            }
        }
    }
    Box(
        Modifier
            .size(maxOf(size, 48.dp))
            .semantics { contentDescription = label }
            .pressFeedback(interaction, BrimShapes.full, 0.92f)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                if (!repeated) step()
                repeated = false
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(
                    size
                )
                .alpha(if (enabled) 1f else 0.35f)
                .clip(BrimShapes.full)
                .background(BrimTheme.colors.edge),
            contentAlignment = Alignment.Center
        ) {
            BrimIcon(icon, contentDescription = null, size = 22.dp)
        }
    }
}
