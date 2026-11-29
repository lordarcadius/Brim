package com.vipuljha.brim.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.LocalContentColor
import com.vipuljha.brim.designsystem.theme.brimShadow

/** The one main action of a screen (DESIGN.md §3.1). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 56.dp,
    textStyle: TextStyle = BrimTheme.type.button
) {
    val colors = BrimTheme.colors
    Row(
        modifier
            .heightIn(min = height)
            .then(if (enabled) Modifier.brimShadow(BrimShapes.full, BrimElevation.button(colors)) else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(BrimShapes.full)
            .background(colors.button)
            .pressable(onClick = onClick, shape = BrimShapes.full, enabled = enabled, pressedScale = 0.96f)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onAccent) {
            if (icon != null) BrimIcon(icon, contentDescription = null, size = 20.dp)
            BrimText(text, textStyle, textAlign = TextAlign.Center)
        }
    }
}

/** Secondary pill on glass, used for quick amounts, "Other" and "Pause today" (DESIGN.md §3.2). */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
    enabled: Boolean = true,
    textStyle: TextStyle = BrimTheme.type.label
) {
    val colors = BrimTheme.colors
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = height)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(BrimShapes.full)
            .background(colors.glass)
            .border(1.dp, colors.edge, BrimShapes.full)
            .pressable(onClick = onClick, shape = BrimShapes.full, enabled = enabled, pressedScale = 0.95f)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) BrimIcon(icon, contentDescription = null, size = 18.dp)
        BrimText(text, textStyle, textAlign = TextAlign.Center)
    }
}

/** A text-only action with a 48 dp touch height (DESIGN.md §3.3). */
@Composable
fun BrimTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = BrimTheme.colors.accentText,
    icon: ImageVector? = null,
    textStyle: TextStyle = BrimTheme.type.bodyStrong
) {
    Row(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(BrimShapes.full)
            .pressable(onClick = onClick, shape = BrimShapes.full, pressedScale = 0.97f)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) BrimIcon(icon, contentDescription = null, size = 18.dp, tint = color)
        BrimText(text, textStyle, color = color)
    }
}

/** Round icon button (stepper −/+, close, back). Always at least 48 dp to touch. */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 18.dp,
    enabled: Boolean = true,
    container: Color = BrimTheme.colors.edge,
    tint: Color = BrimTheme.colors.ink
) {
    Box(
        modifier
            .size(maxOf(size, 48.dp))
            .semantics { this.contentDescription = contentDescription }
            .pressable(onClick = onClick, shape = BrimShapes.full, enabled = enabled, pressedScale = 0.92f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(size)
                .alpha(if (enabled) 1f else 0.35f)
                .clip(BrimShapes.full)
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            BrimIcon(icon, contentDescription = null, size = iconSize, tint = tint)
        }
    }
}
