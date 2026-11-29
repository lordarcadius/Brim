package com.vipuljha.brim.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.LocalContentColor
import com.vipuljha.brim.designsystem.theme.brimShadow

/** The screen background: a soft vertical gradient with a glow at the top (DESIGN.md §2.1). */
fun Modifier.brimBackground(top: Color, bottom: Color, glow: Color): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(listOf(top, bottom)))
    // CSS radial-gradient(80% 30% at 50% 0%): an ellipse, drawn as a circle squashed vertically.
    val rx = maxOf(size.width * 0.8f, 1f)
    val ry = maxOf(size.height * 0.3f, 1f)
    scale(scaleX = 1f, scaleY = ry / rx, pivot = Offset(size.width / 2f, 0f)) {
        drawRect(
            Brush.radialGradient(
                0f to glow,
                0.7f to glow.copy(alpha = 0f),
                center = Offset(size.width / 2f, 0f),
                radius = rx
            ),
            size = Size(size.width, rx)
        )
    }
}

@Composable
fun BrimBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = BrimTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.ink) {
        Box(
            modifier.brimBackground(colors.backgroundTop, colors.backgroundBottom, colors.backgroundGlow),
            content = content
        )
    }
}

enum class GlassLevel { Weak, Normal, Strong }

/** Frosted card: glass fill, 1 dp edge and the card shadow. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = BrimShapes.cardL,
    level: GlassLevel = GlassLevel.Normal,
    shadow: Boolean = true,
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = BrimTheme.colors
    val fill = when (level) {
        GlassLevel.Weak -> colors.glassWeak
        GlassLevel.Normal -> colors.glass
        GlassLevel.Strong -> colors.glassStrong
    }
    Column(
        modifier
            .then(if (shadow) Modifier.brimShadow(shape, BrimElevation.card(colors)) else Modifier)
            .clip(shape)
            .background(fill)
            .border(1.dp, colors.edge, shape)
            .padding(padding),
        content = content
    )
}

/** A glass box without padding or a column, for custom layouts such as the water card. */
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = BrimShapes.hero,
    level: GlassLevel = GlassLevel.Normal,
    shadow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = BrimTheme.colors
    val fill = when (level) {
        GlassLevel.Weak -> colors.glassWeak
        GlassLevel.Normal -> colors.glass
        GlassLevel.Strong -> colors.glassStrong
    }
    Box(
        modifier
            .then(if (shadow) Modifier.brimShadow(shape, BrimElevation.card(colors)) else Modifier)
            .clip(shape)
            .background(fill)
            .border(1.dp, colors.edge, shape),
        content = content
    )
}
