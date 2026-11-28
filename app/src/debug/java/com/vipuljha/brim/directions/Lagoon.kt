package com.vipuljha.brim.directions

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R

@Composable
fun LagoonHome(day: SampleDay, modifier: Modifier = Modifier) {
    val extras = LocalDirection.current
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Today", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                Text("Thursday, 28 Nov", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            StreakChip(day.streakDays)
        }
        Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerLow) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                OrbFlask(day.progress, Modifier.size(width = 116.dp, height = 140.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(day.intakeLabel, style = extras.numeral, color = colors.onSurface)
                    Text(
                        "of ${day.goalLabel} ml",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearWavyProgressIndicator(progress = { day.progress }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Text("${day.remainingLabel} ml to go", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(16.dp), tint = colors.primary)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${day.nextReminderTime} · in ${day.nextReminderMinutes} min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            (listOf(day.glassLabel) + day.quickAdd).sortedBy { it.toInt() }.forEach { amount ->
                val height = ButtonDefaults.MediumContainerHeight
                val padding = PaddingValues(horizontal = 4.dp)
                if (amount == day.glassLabel) {
                    Button(
                        onClick = {},
                        shapes = ButtonDefaults.shapesFor(height),
                        contentPadding = padding,
                        modifier = Modifier.weight(1f).height(height)
                    ) { Text(amount, style = ButtonDefaults.textStyleFor(height), maxLines = 1) }
                } else {
                    FilledTonalButton(
                        onClick = {},
                        shapes = ButtonDefaults.shapesFor(height),
                        contentPadding = padding,
                        modifier = Modifier.weight(1f).height(height)
                    ) { Text(amount, style = ButtonDefaults.textStyleFor(height), maxLines = 1) }
                }
            }
            FilledTonalIconButton(onClick = {}, modifier = Modifier.size(ButtonDefaults.MediumContainerHeight)) {
                Icon(painterResource(R.drawable.ic_add), "Custom amount")
            }
        }
        WeekCard()
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text("Timeline", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                day.timeline.forEach { TimelineRow(it) }
            }
        }
    }
}

private val week = listOf(2100, 1800, 2300, 1500, 2000, 2200, 1250)
private val weekLabels = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
private fun WeekCard() {
    val colors = MaterialTheme.colorScheme
    val goal = 2000f
    val max = 2400f
    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("This week", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("5 of 6 goals hit", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Canvas(Modifier.fillMaxWidth().height(72.dp)) {
                val slot = size.width / week.size
                val barWidth = slot * 0.46f
                val goalY = size.height * (1f - goal / max)
                week.forEachIndexed { index, value ->
                    val top = size.height * (1f - value / max)
                    val isToday = index == week.lastIndex
                    drawRoundRect(
                        color = when {
                            isToday -> colors.tertiary
                            value >= goal -> colors.primary
                            else -> colors.primaryContainer
                        },
                        topLeft = Offset(slot * index + (slot - barWidth) / 2, top),
                        size = Size(barWidth, size.height - top),
                        cornerRadius = CornerRadius(barWidth / 2)
                    )
                }
                drawLine(
                    color = colors.onSurfaceVariant.copy(alpha = 0.5f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                weekLabels.forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineRow(item: TimelineItem) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            item.time,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurfaceVariant,
            modifier = Modifier.width(52.dp)
        )
        Canvas(Modifier.size(12.dp)) {
            when (item.outcome) {
                Outcome.Drank -> drawCircle(colors.primary)
                Outcome.Snoozed -> drawCircle(colors.tertiary, style = Stroke(width = 2.5.dp.toPx()))
                Outcome.Missed -> drawCircle(colors.outline, style = Stroke(width = 1.5.dp.toPx()))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            item.label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (item.outcome == Outcome.Drank) colors.onSurface else colors.onSurfaceVariant
        )
    }
}

@Composable
fun LagoonAlert(alert: SampleAlert, modifier: Modifier = Modifier) {
    val extras = LocalDirection.current
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().background(extras.alertBackground)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = if (colors.surface.luminance() <
                    0.5f
                ) {
                    colors.surfaceContainerHigh
                } else {
                    colors.surfaceContainerLowest
                },
                shadowElevation = 2.dp
            ) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(16.dp), tint = colors.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Reminder · ${alert.time}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Sip break", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
                    Spacer(Modifier.height(16.dp))
                    OrbFlask(alert.progress, Modifier.size(width = 132.dp, height = 160.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        alert.progressLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {},
                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.LargeContainerHeight),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.LargeContainerHeight),
                        modifier = Modifier.fillMaxWidth().height(ButtonDefaults.LargeContainerHeight)
                    ) {
                        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "I drank · ${alert.glassLabel} ml",
                            style = ButtonDefaults.textStyleFor(ButtonDefaults.LargeContainerHeight)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {},
                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                        contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
                        modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight)
                    ) {
                        Icon(painterResource(R.drawable.ic_snooze), null)
                        Spacer(Modifier.width(8.dp))
                        Text("Later", style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        alert.snoozeMinutes.forEach { minutes ->
                            FilterChip(
                                selected = minutes == alert.defaultSnooze,
                                onClick = {},
                                label = { Text("$minutes min") }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Next reminder after this one: 15:48",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
        }
    }
}
