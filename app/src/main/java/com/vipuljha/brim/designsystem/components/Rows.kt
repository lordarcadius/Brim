package com.vipuljha.brim.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme

/** Settings-style row: optional icon tile, title, subtitle and a trailing value (DESIGN.md §3.20). */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    value: String? = null,
    valueColor: Color = BrimTheme.colors.ink2,
    titleColor: Color = BrimTheme.colors.ink,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    titleModifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(
                if (onClick !=
                    null
                ) {
                    Modifier.pressable(onClick = onClick, shape = BrimShapes.row, pressedScale = 0.98f)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) IconTile(icon)
        // At large font sizes the value or action moves under the text so words don't break.
        val stack = LocalDensity.current.fontScale >= LARGE_FONT && (value != null || trailing != null)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BrimText(title, BrimTheme.type.rowTitle, color = titleColor, modifier = titleModifier)
            if (subtitle != null) BrimText(subtitle, BrimTheme.type.callout, color = BrimTheme.colors.ink2)
            if (stack) {
                Box(Modifier.padding(top = 6.dp)) {
                    if (value != null) BrimText(value, BrimTheme.type.body, color = valueColor)
                    trailing?.invoke()
                }
            }
        }
        if (!stack) {
            if (value != null) BrimText(value, BrimTheme.type.body, color = valueColor)
            trailing?.invoke()
        }
        if (showChevron) BrimIcon(BrimIcons.Chevron, null, size = 16.dp, tint = BrimTheme.colors.ink2)
    }
}

@Composable
fun RowDivider(modifier: Modifier = Modifier, inset: Int = 0) {
    Box(
        modifier
            .padding(start = inset.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(BrimTheme.colors.divider)
    )
}

/** Settings group header ("Reminders", "Your data"). */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    BrimText(
        text,
        BrimTheme.type.section,
        color = BrimTheme.colors.ink2,
        modifier = modifier
            .padding(start = 4.dp)
            .semantics {
                heading()
            }
    )
}

/** A glass card holding rows separated by dividers. */
@Composable
fun RowGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(
        modifier,
        shape = BrimShapes.card,
        padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        content = content
    )
}

/** Radio card with title, body and an optional tag (style picker, onboarding style choice). */
@Composable
fun OptionCard(
    title: String,
    body: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    note: String? = null
) {
    val colors = BrimTheme.colors
    val border by animateColorAsState(
        if (selected) colors.accent else colors.edge,
        BrimTheme.motion.effects.spec(),
        label = "optionBorder"
    )
    val fill by animateColorAsState(
        if (selected) colors.accentSoft else colors.glass,
        BrimTheme.motion.effects.spec(),
        label = "optionFill"
    )
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .pressFeedback(interaction, BrimShapes.row, 0.98f)
            .clip(BrimShapes.row)
            .background(fill)
            .border(if (selected) 1.5.dp else 1.dp, border, BrimShapes.row)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RadioDot(selected, Modifier.padding(top = 2.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrimText(title, BrimTheme.type.option, modifier = Modifier.weight(1f, fill = false))
                if (tag != null) Tag(tag)
            }
            BrimText(body, BrimTheme.type.callout, color = colors.ink2)
            if (note !=
                null
            ) {
                BrimText(
                    note,
                    BrimTheme.type.micro.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(600)),
                    color = colors.accentText
                )
            }
        }
    }
}

@Composable
fun RadioDot(selected: Boolean, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    Box(
        modifier
            .size(22.dp)
            .clip(BrimShapes.full)
            .border(if (selected) 6.dp else 2.dp, if (selected) colors.accent else colors.outline, BrimShapes.full)
    )
}

@Composable
fun Tag(text: String, modifier: Modifier = Modifier) {
    BrimText(
        text,
        BrimTheme.type.tag,
        color = BrimTheme.colors.accentText,
        modifier = modifier
            .clip(
                BrimShapes.s
            )
            .background(BrimTheme.colors.accentSoft)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

enum class StatusTone { Good, Warn, Neutral }

/** Short status at the end of a row: "On", "All set", "Not needed". */
@Composable
fun StatusText(text: String, tone: StatusTone, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    val color = when (tone) {
        StatusTone.Good -> colors.good
        StatusTone.Warn -> colors.warnIcon
        StatusTone.Neutral -> colors.ink2
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (tone == StatusTone.Good) BrimIcon(BrimIcons.Check, null, size = 14.dp, tint = color)
        BrimText(text, BrimTheme.type.captionStrong, color = color)
    }
}

/** Font scale from which rows and grids switch to their large-text layout (DESIGN.md §11). */
const val LARGE_FONT = 1.5f
