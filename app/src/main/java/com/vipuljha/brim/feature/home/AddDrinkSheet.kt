package com.vipuljha.brim.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.AmountSlider
import com.vipuljha.brim.designsystem.components.BrimIcon
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.ChipStyle
import com.vipuljha.brim.designsystem.components.PrimaryButton
import com.vipuljha.brim.designsystem.components.Stepper
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.amountText
import com.vipuljha.brim.ui.timeText
import com.vipuljha.brim.ui.unitLabel
import com.vipuljha.brim.ui.volumeText
import java.time.LocalTime

enum class DrinkDay { Now, Today, Yesterday }

@Immutable
data class AddDrinkState(
    val amountMl: Int = 250,
    val time: LocalTime,
    val day: DrinkDay = DrinkDay.Now,
    val ounces: Boolean = false
)

val AddDrinkPresets = listOf(100, 200, 330, 400, 500, 750)

/** The body of the "Add a drink" sheet (DESIGN.md §8.6). */
@Composable
fun ColumnScope.AddDrinkContent(
    state: AddDrinkState,
    onAmountChange: (Int) -> Unit,
    onWhenClick: () -> Unit,
    onAdd: () -> Unit
) {
    val step = volumeText(50, state.ounces)
    Stepper(
        value = state.amountMl,
        valueText = amountText(state.amountMl, state.ounces),
        unit = unitLabel(state.ounces),
        onValueChange = onAmountChange,
        step = 50,
        min = 50,
        max = 1000,
        decreaseLabel = stringResource(R.string.amount_less, step),
        increaseLabel = stringResource(R.string.amount_more, step)
    )
    AmountSlider(
        value = state.amountMl,
        onValueChange = onAmountChange,
        label = stringResource(R.string.amount_label),
        minLabel = volumeText(50, state.ounces),
        maxLabel = volumeText(1000, state.ounces)
    )
    ChipGroup(
        options = AddDrinkPresets.map { ChipOption(it, amountText(it, state.ounces)) },
        selected = state.amountMl.takeIf { it in AddDrinkPresets },
        onSelect = onAmountChange,
        columns = 6,
        style = ChipStyle.Solid,
        height = 44.dp,
        spacing = 6.dp
    )
    WhenRow(
        value = when (state.day) {
            DrinkDay.Now -> stringResource(R.string.add_now, timeText(state.time))
            DrinkDay.Today -> stringResource(R.string.add_today_at, timeText(state.time))
            DrinkDay.Yesterday -> stringResource(R.string.add_yesterday_at, timeText(state.time))
        },
        onClick = onWhenClick
    )
    PrimaryButton(
        text = stringResource(R.string.add_button, volumeText(state.amountMl, state.ounces)),
        onClick = onAdd,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun WhenRow(value: String, onClick: () -> Unit) {
    val colors = BrimTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(BrimShapes.row)
            .background(colors.surface)
            .border(1.dp, colors.line, BrimShapes.row)
            .pressable(onClick = onClick, shape = BrimShapes.row, pressedScale = 0.98f)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BrimIcon(BrimIcons.Clock, null, size = 20.dp, tint = colors.ink2)
        BrimText(
            stringResource(R.string.add_when),
            BrimTheme.type.body.copy(fontWeight = FontWeight(550)),
            modifier = Modifier.weight(1f)
        )
        BrimText(value, BrimTheme.type.body, color = colors.ink2)
        BrimIcon(BrimIcons.Chevron, null, size = 16.dp, tint = colors.ink2)
    }
}
