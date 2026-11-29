package com.vipuljha.brim.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.BrimTextButton
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.ChipStyle
import com.vipuljha.brim.designsystem.components.PrimaryButton
import com.vipuljha.brim.designsystem.components.TimeWheel
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import java.time.LocalTime

/**
 * The body of the time picker sheet (DESIGN.md §3.9b): wheels, common times and a Set button.
 * "Type a time" swaps the wheels for two number fields.
 */
@Composable
fun ColumnScope.TimePickerContent(
    time: LocalTime,
    commonTimes: List<LocalTime>,
    onTimeChange: (LocalTime) -> Unit,
    onSet: () -> Unit
) {
    var typing by rememberSaveable { mutableStateOf(false) }
    if (typing) {
        TypedTime(time, onTimeChange)
    } else {
        TimeWheel(
            hour = time.hour,
            minute = time.minute,
            is24Hour = is24Hour(),
            onChange = { h, m -> onTimeChange(LocalTime.of(h, m)) },
            hourLabel = stringResource(R.string.time_hour),
            minuteLabel = stringResource(R.string.time_minute),
            periodLabels = stringResource(R.string.time_am) to stringResource(R.string.time_pm)
        )
    }
    if (commonTimes.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BrimText(stringResource(R.string.time_common), BrimTheme.type.caption, color = BrimTheme.colors.ink2)
            ChipGroup(
                options = commonTimes.map { ChipOption(it, timeText(it)) },
                selected = time,
                onSelect = onTimeChange,
                columns = commonTimes.size,
                style = ChipStyle.Solid,
                height = 44.dp
            )
        }
    }
    PrimaryButton(stringResource(R.string.time_set, timeText(time)), onSet, Modifier.fillMaxWidth())
    BrimTextButton(
        text = stringResource(if (typing) R.string.time_use_wheels else R.string.time_type),
        onClick = { typing = !typing },
        icon = if (typing) BrimIcons.Clock else BrimIcons.Keyboard,
        modifier = Modifier.align(Alignment.CenterHorizontally)
    )
}

@Composable
private fun TypedTime(time: LocalTime, onTimeChange: (LocalTime) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        NumberField(
            value = time.hour,
            range = 0..23,
            label = stringResource(R.string.time_hour),
            modifier = Modifier.weight(1f)
        ) { onTimeChange(time.withHour(it)) }
        BrimText(":", BrimTheme.type.title1, color = BrimTheme.colors.accentText)
        NumberField(
            value = time.minute,
            range = 0..59,
            label = stringResource(R.string.time_minute),
            modifier = Modifier.weight(1f)
        ) { onTimeChange(time.withMinute(it)) }
    }
}

@Composable
private fun NumberField(value: Int, range: IntRange, label: String, modifier: Modifier, onValue: (Int) -> Unit) {
    val colors = BrimTheme.colors
    var text by rememberSaveable(value) { mutableStateOf("%02d".format(value)) }
    BasicTextField(
        value = text,
        onValueChange = { input ->
            val digits = input.filter(Char::isDigit).take(2)
            text = digits
            digits.toIntOrNull()?.takeIf { it in range }?.let(onValue)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = BrimTheme.type.amount.copy(color = colors.ink, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(colors.accent),
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(BrimShapes.card)
            .background(colors.surface)
            .border(1.dp, colors.line, BrimShapes.card)
            .padding(vertical = 16.dp)
            .semantics { contentDescription = label }
    )
}
