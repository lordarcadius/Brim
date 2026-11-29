package com.vipuljha.brim.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimIcon
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import java.time.LocalTime

/** One line in a day's timeline: a drink or a reminder that wasn't answered with a drink. */
@Immutable
sealed interface TimelineItem {
    val id: Long
    val time: LocalTime

    @Immutable
    data class Drink(override val id: Long, override val time: LocalTime, val ml: Int, val fromReminder: Boolean) :
        TimelineItem

    @Immutable
    data class Missed(override val id: Long, override val time: LocalTime) : TimelineItem

    @Immutable
    data class Snoozed(override val id: Long, override val time: LocalTime, val minutes: Int) : TimelineItem
}

@Composable
fun TimelineRow(
    item: TimelineItem,
    ounces: Boolean,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = BrimTheme.colors
    val isDrink = item is TimelineItem.Drink
    val title = when (item) {
        is TimelineItem.Drink -> volumeText(item.ml, ounces)
        is TimelineItem.Missed -> stringResource(R.string.timeline_missed)
        is TimelineItem.Snoozed -> stringResource(R.string.timeline_snoozed)
    }
    val subtitle = when (item) {
        is TimelineItem.Drink -> stringResource(
            if (item.fromReminder) R.string.timeline_from_reminder else R.string.timeline_added_by_you
        )

        is TimelineItem.Missed -> stringResource(R.string.timeline_no_response)

        is TimelineItem.Snoozed -> stringResource(R.string.timeline_later, durationText(item.minutes))
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .background(if (selected) colors.accentSoft else colors.rowBg)
            .then(
                if (onClick !=
                    null
                ) {
                    Modifier.pressable(onClick = onClick, shape = BrimShapes.row, pressedScale = 0.99f)
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BrimText(
            timeText(item.time),
            BrimTheme.type.caption,
            color = colors.ink2,
            maxLines = 1,
            modifier = Modifier.width(timeColumnWidth())
        )
        Box(
            Modifier
                .size(32.dp)
                .clip(BrimShapes.full)
                .background(if (isDrink) colors.accentSoft else Color.Transparent)
                .then(if (isDrink) Modifier else Modifier.border(1.5.dp, colors.outline, BrimShapes.full)),
            contentAlignment = Alignment.Center
        ) {
            BrimIcon(
                if (isDrink) BrimIcons.Drop else BrimIcons.Bell,
                contentDescription = null,
                size = 15.dp,
                tint = if (isDrink) colors.accentText else colors.ink2
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            BrimText(
                title,
                if (isDrink) {
                    BrimTheme.type.bodyStrong
                } else {
                    BrimTheme.type.body.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight(500)
                    )
                },
                color = if (isDrink) colors.ink else colors.ink2
            )
            BrimText(
                subtitle,
                BrimTheme.type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = colors.ink2
            )
        }
        if (showChevron &&
            isDrink
        ) {
            BrimIcon(
                BrimIcons.Chevron,
                null,
                size = 16.dp,
                tint = if (selected) colors.accentText else colors.outlineStrong
            )
        }
    }
}

@Composable
fun TimelineDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .background(BrimTheme.colors.rowBg)
            .padding(horizontal = 16.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 1.dp, max = 1.dp)
                .background(BrimTheme.colors.divider)
        )
    }
}

/** Wide enough for the longest time in the current font, so every row lines up and nothing clips. */
@Composable
private fun timeColumnWidth(): Dp {
    val style = BrimTheme.type.caption
    val samples = listOf(timeText(LocalTime.of(10, 58)), timeText(LocalTime.of(20, 58)))
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(samples, style, density) {
        with(density) { samples.maxOf { measurer.measure(it, style).size.width }.toDp() + 2.dp }
    }
}
