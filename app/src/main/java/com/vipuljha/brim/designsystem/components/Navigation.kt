package com.vipuljha.brim.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.brimShadow

@Immutable
data class NavItem(val label: String, val icon: ImageVector)

/** Floating glass tab bar (DESIGN.md §3.17). The selected pill slides between tabs. */
@Composable
fun TabBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null
) {
    val colors = BrimTheme.colors
    val animatedIndex by animateFloatAsState(
        selectedIndex.toFloat(),
        if (BrimTheme.reducedMotion) BrimTheme.motion.effectsFast.spec() else BrimTheme.motion.spatial.spec(),
        label = "tabPill"
    )
    val hideLabels = LocalDensity.current.fontScale >= 1.5f
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(72.dp)
            .brimShadow(BrimShapes.full, BrimElevation.card(colors))
            .clip(BrimShapes.full)
            .backdropBlur(backdrop, BrimShapes.full, BlurRadiusSpec.uniform(40.dp))
            .background(if (backdrop != null) colors.barGlass else colors.glassStrong)
            .border(1.dp, colors.edge, BrimShapes.full)
            .padding(8.dp)
    ) {
        val itemWidth = maxWidth / items.size
        if (selectedIndex in items.indices) {
            Box(
                Modifier
                    .offset { IntOffset((itemWidth * animatedIndex).roundToPx(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(BrimShapes.full)
                    .background(colors.accentSoft)
            )
        }
        Row(
            Modifier
                .fillMaxSize()
                .selectableGroup()
        ) {
            items.forEachIndexed { index, item ->
                NavButton(
                    item,
                    index == selectedIndex,
                    hideLabels,
                    {
                        onSelect(index)
                    },
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

/** The tab bar's vertical twin for medium and expanded widths (DESIGN.md §3.18). */
@Composable
fun NavRail(items: List<NavItem>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    Column(
        modifier
            .width(80.dp)
            .brimShadow(BrimShapes.full, BrimElevation.card(colors))
            .clip(BrimShapes.full)
            .background(colors.glassStrong)
            .border(1.dp, colors.edge, BrimShapes.full)
            .padding(8.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val fill by animateColorAsState(
                if (selected) colors.accentSoft else colors.accentSoft.copy(alpha = 0f),
                BrimTheme.motion.effects.spec(),
                label = "railPill"
            )
            NavButton(
                item,
                selected,
                hideLabel = false,
                onClick = { onSelect(index) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(BrimShapes.full)
                    .background(fill)
            )
        }
    }
}

@Composable
private fun NavButton(item: NavItem, selected: Boolean, hideLabel: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = BrimTheme.colors
    val tint by animateColorAsState(
        if (selected) colors.accentText else colors.ink2,
        BrimTheme.motion.effects.spec(),
        label = "navTint"
    )
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressFeedback(interaction, BrimShapes.full, 0.95f)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .then(if (hideLabel) Modifier.semantics { contentDescription = item.label } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        BrimIcon(item.icon, contentDescription = null, size = 22.dp, tint = tint)
        if (!hideLabel) {
            BrimText(
                item.label,
                BrimTheme.type.tag.copy(fontWeight = FontWeight(if (selected) 600 else 500)),
                color = tint,
                maxLines = 1
            )
        }
    }
}
