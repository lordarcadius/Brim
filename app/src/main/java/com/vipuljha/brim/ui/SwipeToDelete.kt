package com.vipuljha.brim.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.components.BrimIcon
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * A row that slides left to reveal Delete; past 40% of its width a release deletes it (DESIGN.md §4.4, L2).
 * TalkBack gets a "Delete" action instead of the gesture.
 */
@Composable
fun SwipeToDelete(
    deleteLabel: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = BrimTheme.colors
    val motion = BrimTheme.motion
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val offset = remember { Animatable(0f) }
    val revealPx = with(LocalDensity.current) { 96.dp.toPx() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(
        modifier.semantics {
            customActions =
                listOf(
                    CustomAccessibilityAction(deleteLabel) {
                        onDelete()
                        true
                    }
                )
        }
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        Box(
            Modifier
                .matchParentSize()
                .background(colors.dangerSolid)
        ) {
            Column(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(96.dp)
                    .fillMaxHeight()
                    .pressable(onClick = onDelete, shape = BrimShapes.xs, pressedScale = 1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                BrimIcon(BrimIcons.Trash, null, size = 18.dp, tint = colors.onAccent)
                BrimText(deleteLabel, BrimTheme.type.captionStrong, color = colors.onAccent)
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { rawDelta ->
                        // Drags come in screen pixels, the offset follows the layout direction.
                        val delta = if (rtl) -rawDelta else rawDelta
                        scope.launch {
                            val before = offset.value
                            val next = (before + delta).coerceIn(-widthPx, 0f)
                            offset.snapTo(next)
                            val threshold = -widthPx * 0.4f
                            if (before > threshold &&
                                next <= threshold
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            }
                        }
                    },
                    onDragStopped = {
                        when {
                            offset.value <= -widthPx * 0.4f -> {
                                offset.animateTo(-widthPx, motion.spatial.spec())
                                onDelete()
                                offset.snapTo(0f)
                            }

                            offset.value <= -revealPx / 2f -> offset.animateTo(-revealPx, motion.spatial.spec())

                            else -> offset.animateTo(0f, motion.spatial.spec())
                        }
                    }
                )
        ) { content() }
    }
}
