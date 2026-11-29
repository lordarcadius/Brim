package com.vipuljha.brim.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.Stepper
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.ui.format.ML_PER_US_FL_OZ
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * A [Stepper] for an amount kept in ml. In fl oz it steps in whole ounces ([ozStep]) rather than
 * converted ml steps, so the goal moves 64, 72, 80 fl oz instead of 67.6, 76.1, 84.5.
 */
@Composable
fun VolumeStepper(
    ml: Int,
    ounces: Boolean,
    onChange: (Int) -> Unit,
    mlStep: Int,
    ozStep: Int,
    minMl: Int,
    maxMl: Int,
    @StringRes lessLabel: Int,
    @StringRes moreLabel: Int,
    modifier: Modifier = Modifier
) {
    if (!ounces) {
        val step = volumeText(mlStep, false)
        Stepper(
            value = ml,
            valueText = amountText(ml, false),
            unit = unitLabel(false),
            onValueChange = onChange,
            step = mlStep,
            min = minMl,
            max = maxMl,
            decreaseLabel = stringResource(lessLabel, step),
            increaseLabel = stringResource(moreLabel, step),
            modifier = modifier
        )
        return
    }
    val oz = (ml / ML_PER_US_FL_OZ).roundToInt()
    val step = stringResource(R.string.volume_format, ozStep.toString(), unitLabel(true))
    Stepper(
        value = oz,
        valueText = oz.toString(),
        unit = unitLabel(true),
        onValueChange = { onChange(Volume.ofFlOz(it.toDouble()).ml) },
        step = ozStep,
        min = ceil(minMl / ML_PER_US_FL_OZ).toInt(),
        max = floor(maxMl / ML_PER_US_FL_OZ).toInt(),
        decreaseLabel = stringResource(lessLabel, step),
        increaseLabel = stringResource(moreLabel, step),
        modifier = modifier
    )
}
