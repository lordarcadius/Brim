package com.vipuljha.brim.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.LocalContentColor

/** Text in Brim's type roles. Color defaults to the surrounding content color. */
@Composable
fun BrimText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val resolved = color.takeOrElse { LocalContentColor.current.takeOrElse { BrimTheme.colors.ink } }
    BasicText(
        text = text,
        modifier = modifier,
        style = if (textAlign !=
            null
        ) {
            style.copy(color = resolved, textAlign = textAlign)
        } else {
            style.copy(color = resolved)
        },
        maxLines = maxLines,
        overflow = overflow
    )
}

private inline fun Color.takeOrElse(block: () -> Color): Color = if (this != Color.Unspecified) this else block()

@Composable
fun BrimIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Color.Unspecified
) {
    val color = tint.takeOrElse { LocalContentColor.current.takeOrElse { BrimTheme.colors.ink } }
    Image(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(color)
    )
}

/** Brim's press feedback (DESIGN.md §4.4, S4): a gentle scale and a faint overlay, no ripple. */
fun Modifier.pressFeedback(interaction: InteractionSource, shape: Shape, pressedScale: Float = 0.97f): Modifier =
    composed {
        val pressed by interaction.collectIsPressedAsState()
        val motion = BrimTheme.motion
        val reduced = BrimTheme.reducedMotion
        val scale by animateFloatAsState(
            targetValue = if (pressed && !reduced) pressedScale else 1f,
            animationSpec = motion.spatialFast.spec(),
            label = "pressScale"
        )
        val overlayAlpha by animateFloatAsState(
            targetValue = if (pressed) 1f else 0f,
            animationSpec = motion.effectsFast.spec(),
            label = "pressOverlay"
        )
        val overlay = if (BrimTheme.colors.isDark) {
            Color.White.copy(
                alpha = 0.06f
            )
        } else {
            BrimTheme.colors.ink.copy(alpha = 0.05f)
        }
        this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawWithContent {
                drawContent()
                if (overlayAlpha > 0f) {
                    drawOutline(shape.createOutline(size, layoutDirection, this), overlay, alpha = overlayAlpha)
                }
            }
    }

/** A clickable surface with Brim's press feedback. */
fun Modifier.pressable(
    onClick: () -> Unit,
    shape: Shape,
    enabled: Boolean = true,
    role: Role = Role.Button,
    pressedScale: Float = 0.97f,
    onClickLabel: String? = null
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    this
        .pressFeedback(interaction, shape, pressedScale)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick
        )
}
