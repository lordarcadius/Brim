package com.vipuljha.brim.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.vipuljha.brim.designsystem.theme.BrimTheme
import kotlin.math.roundToInt

/**
 * A number whose changed digits roll: up when it grows, down when it shrinks (DESIGN.md §4.4, H4).
 * Digits are matched from the right, so the ones digit keeps its slot when a digit is added.
 */
@Composable
fun DigitCounter(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val motion = BrimTheme.motion
    val reduced = BrimTheme.reducedMotion
    var previous by remember { mutableStateOf(text) }
    val growing = numericValue(text) >= numericValue(previous)
    SideEffect { previous = text }

    // Rolling digits lose their text baseline mid-animation, so report it from a plain measurement.
    val measurer = rememberTextMeasurer()
    val baseline = remember(text, style) { measurer.measure(text, style).firstBaseline }
    Row(
        modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height, mapOf(FirstBaseline to baseline.roundToInt())) {
                    placeable.place(0, 0)
                }
            }
            .animateContentSize(motion.spatial.spec(IntSize.VisibilityThreshold))
            .clearAndSetSemantics { this.text = AnnotatedString(text) }
    ) {
        text.forEachIndexed { index, char ->
            val slotFromRight = text.length - index
            androidx.compose.runtime.key(slotFromRight) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        if (reduced) {
                            fadeIn(motion.effectsFast.spec()) togetherWith fadeOut(motion.effectsFast.spec())
                        } else {
                            val direction = if (growing) 1 else -1
                            (
                                slideInVertically(motion.spatial.spec(IntOffset.VisibilityThreshold)) {
                                    (it * 0.6f * direction).toInt()
                                } +
                                    fadeIn(motion.effects.spec())
                                ) togetherWith (
                                slideOutVertically(motion.spatial.spec(IntOffset.VisibilityThreshold)) {
                                    (-it * 0.6f * direction).toInt()
                                } +
                                    fadeOut(motion.effects.spec())
                                ) using SizeTransform(clip = true)
                        }
                    },
                    label = "digit"
                ) { digit ->
                    BrimText(digit.toString(), style, color = color)
                }
            }
        }
    }
}

internal fun numericValue(text: String): Double = text.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0
