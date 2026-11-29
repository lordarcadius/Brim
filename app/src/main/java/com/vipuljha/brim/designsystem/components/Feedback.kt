package com.vipuljha.brim.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.brimShadow

/** Amber banner shown only when something needs attention (DESIGN.md §3.14). */
@Composable
fun Banner(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    val colors = BrimTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(BrimShapes.row)
            .background(colors.warnBg)
            .border(1.dp, colors.warnBorder, BrimShapes.row)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BrimIcon(icon, contentDescription = null, size = 20.dp, tint = colors.warnIcon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            BrimText(
                title,
                BrimTheme.type.captionStrong.copy(fontSize = BrimTheme.type.callout.fontSize),
                color = colors.warnInk
            )
            if (body !=
                null
            ) {
                BrimText(
                    body,
                    BrimTheme.type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                    color = colors.warnSub
                )
            }
        }
        if (actionLabel != null) {
            Box(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(BrimShapes.full)
                    .background(colors.button)
                    .pressable(onClick = onAction, shape = BrimShapes.full, pressedScale = 0.95f)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                BrimText(
                    actionLabel,
                    BrimTheme.type.captionStrong.copy(fontSize = BrimTheme.type.callout.fontSize),
                    color = colors.onAccent
                )
            }
        }
    }
}

/** Dark toast with one action, used for Undo (DESIGN.md §3.15). */
@Composable
fun UndoToast(message: String, actionLabel: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .brimShadow(BrimShapes.row, BrimElevation.toast)
            .clip(BrimShapes.row)
            .background(colors.toast)
            .padding(start = 18.dp, end = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrimIcon(BrimIcons.Check, contentDescription = null, size = 18.dp, tint = colors.toastAction)
        BrimText(
            message,
            BrimTheme.type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(550)),
            color = colors.onAccent,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
        )
        BrimTextButton(
            actionLabel,
            onAction,
            color = colors.toastAction,
            textStyle = BrimTheme.type.bodyStrong.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(650))
        )
    }
}

enum class BadgeTone { Accent, Good }

@Composable
fun Badge(text: String, modifier: Modifier = Modifier, tone: BadgeTone = BadgeTone.Accent, icon: ImageVector? = null) {
    val colors = BrimTheme.colors
    val (fg, bg) = when (tone) {
        BadgeTone.Accent -> colors.accentText to colors.accentSoft
        BadgeTone.Good -> colors.good to colors.goodSoft
    }
    Row(
        modifier
            .clip(BrimShapes.m)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) BrimIcon(icon, null, size = 14.dp, tint = fg)
        BrimText(text, BrimTheme.type.captionStrong, color = fg, maxLines = 1)
    }
}

/** Soft accent note, e.g. "Your stats fill in as you use Brim." */
@Composable
fun Callout(text: String, modifier: Modifier = Modifier, icon: ImageVector = BrimIcons.Info) {
    val colors = BrimTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(
                BrimShapes.l
            )
            .background(colors.accentSoft)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BrimIcon(icon, null, size = 18.dp, tint = colors.accentText, modifier = Modifier.padding(top = 1.dp))
        BrimText(text, BrimTheme.type.callout, color = colors.ink, modifier = Modifier.weight(1f))
    }
}

/** Seven streak bars: met days in accent, others as track (DESIGN.md §3.21). */
@Composable
fun StreakDots(metDays: Int, modifier: Modifier = Modifier, days: Int = 7) {
    val colors = BrimTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(days) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(BrimShapes.full)
                    .background(
                        if (index <
                            metDays
                        ) {
                            colors.accent
                        } else {
                            colors.track
                        }
                    )
            )
        }
    }
}

/** Small square tile holding an icon, used at the start of rows. */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = BrimTheme.colors.accentText,
    background: Color = BrimTheme.colors.accentSoft
) {
    Box(
        modifier
            .size(36.dp)
            .clip(BrimShapes.m)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        BrimIcon(icon, contentDescription = null, size = 18.dp, tint = tint)
    }
}
