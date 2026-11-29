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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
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
    onSet: () -> Unit,
    error: String? = null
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
    if (error != null) BrimText(error, BrimTheme.type.callout, color = BrimTheme.colors.warnInk)
    PrimaryButton(
        stringResource(R.string.time_set, timeText(time)),
        onSet,
        Modifier.fillMaxWidth(),
        enabled = error == null
    )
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
    // The text isn't reset by each value it reports, or typing "13" would end up as "03". It follows
    // the value only when that changes from outside (a common-time chip), and it's selected on focus,
    // so typing replaces it.
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue("%02d".format(value)))
    }
    var focused by remember { mutableStateOf(false) }
    // The first digit after focusing starts a new number, wherever the tap left the cursor.
    var fresh by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) {
        if (field.text.toIntOrNull() != value || !focused) field = TextFieldValue("%02d".format(value))
    }
    BasicTextField(
        value = field,
        onValueChange = { input ->
            val added = input.text.length - field.text.length
            val typed = if (fresh && added > 0) {
                val end = input.selection.start.coerceIn(added, input.text.length)
                input.text.substring(end - added, end)
            } else {
                input.text
            }
            if (input.text != field.text) fresh = false
            val digits = typed.filter(Char::isDigit).take(2)
            field = TextFieldValue(digits, TextRange(digits.length))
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
            .onFocusChanged { state ->
                if (state.isFocused && !focused) {
                    fresh = true
                    field = field.copy(selection = TextRange(0, field.text.length))
                }
                focused = state.isFocused
            }
            .semantics { contentDescription = label }
    )
}
