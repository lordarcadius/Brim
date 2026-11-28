package com.vipuljha.brim.directions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R

@Composable
private fun isDarkScheme() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
fun StreakChip(days: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = colors.tertiaryContainer, modifier = modifier) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_local_fire_department),
                null,
                Modifier.size(16.dp),
                tint = colors.onTertiaryContainer
            )
            Spacer(Modifier.width(4.dp))
            Text("$days days", style = MaterialTheme.typography.labelLarge, color = colors.onTertiaryContainer)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeepCurrentHome(day: SampleDay, modifier: Modifier = Modifier) {
    val extras = LocalDirection.current
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val captionStyle = MaterialTheme.typography.titleMedium
    val goalStyle = MaterialTheme.typography.labelLarge
    val numeral = remember(day.intakeLabel, extras.numeral) { measurer.measure(day.intakeLabel, extras.numeral) }
    val caption = remember(day.goalLabel, captionStyle) {
        measurer.measure("of ${day.goalLabel} ml · ${day.remainingLabel} to go", captionStyle)
    }
    val goal = remember(day.goalLabel, goalStyle) { measurer.measure("Goal · ${day.goalLabel} ml", goalStyle) }
    val dark = isDarkScheme()
    val aboveWater = if (dark) colors.primary else colors.onSurface
    val goalColor = colors.onSurfaceVariant
    // 100% fills to 80% of the height so the goal line stays clear of the header.
    val fillRange = 0.8f
    Box(modifier.fillMaxSize()) {
        FullScreenWater(day.progress * fillRange, Modifier.fillMaxSize()) { front, waterline ->
            val goalY = size.height * (1f - fillRange)
            drawLine(
                color = goalColor.copy(alpha = 0.6f),
                start = Offset(20.dp.toPx(), goalY),
                end = Offset(size.width - 20.dp.toPx(), goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
            )
            drawText(
                goal,
                color = goalColor,
                topLeft = Offset(size.width - 20.dp.toPx() - goal.size.width, goalY - goal.size.height - 4.dp.toPx())
            )
            val topLeft = Offset(20.dp.toPx(), waterline - numeral.size.height * 0.62f)
            drawText(numeral, color = aboveWater, topLeft = topLeft)
            clipPath(front) { drawText(numeral, color = extras.onWater, topLeft = topLeft) }
            drawText(
                caption,
                color = extras.onWater,
                topLeft = Offset(24.dp.toPx(), topLeft.y + numeral.size.height + 4.dp.toPx())
            )
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Thursday", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                Spacer(Modifier.weight(1f))
                StreakChip(day.streakDays)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(18.dp), tint = colors.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    "Next sip in ${day.nextReminderMinutes} min",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(136.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(if (dark) colors.primary else colors.surfaceContainerLowest),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        null,
                        Modifier.size(32.dp),
                        tint = if (dark) colors.onPrimary else colors.primary
                    )
                    Text(
                        "${day.glassLabel} ml",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (dark) colors.onPrimary else colors.primary
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            HorizontalFloatingToolbar(expanded = true) {
                day.quickAdd.forEach { TextButton(onClick = {}) { Text("$it ml") } }
                IconButton(onClick = {}) { Icon(painterResource(R.drawable.ic_water_drop), "Custom amount") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeepCurrentAlert(alert: SampleAlert, modifier: Modifier = Modifier) {
    val extras = LocalDirection.current
    val colors = MaterialTheme.colorScheme
    val dark = isDarkScheme()
    Box(modifier.fillMaxSize().background(colors.surface)) {
        FullScreenWater(0.8f, Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(28.dp))
            Text(alert.time, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Text("Water o'clock!", style = MaterialTheme.typography.displayMedium, color = colors.onSurface)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(208.dp)
                    .clip(MaterialShapes.SoftBurst.toShape())
                    .background(extras.onWater.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(painterResource(R.drawable.ic_local_drink), null, Modifier.size(56.dp), tint = extras.onWater)
                    Text("${alert.glassLabel} ml", style = MaterialTheme.typography.titleLarge, color = extras.onWater)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(alert.progressLine, style = MaterialTheme.typography.bodyLarge, color = extras.onWater)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {},
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraLargeContainerHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraLargeContainerHeight),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (dark) colors.primary else colors.surfaceContainerLowest,
                    contentColor = if (dark) colors.onPrimary else colors.primary
                ),
                modifier = Modifier.fillMaxWidth().height(ButtonDefaults.ExtraLargeContainerHeight)
            ) {
                Text("I drank", style = ButtonDefaults.textStyleFor(ButtonDefaults.ExtraLargeContainerHeight))
            }
            Spacer(Modifier.height(16.dp))
            Text("Later", style = MaterialTheme.typography.labelLarge, color = extras.onWater)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                alert.snoozeMinutes.forEachIndexed { index, minutes ->
                    ToggleButton(
                        checked = minutes == alert.defaultSnooze,
                        onCheckedChange = {},
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            alert.snoozeMinutes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("$minutes min")
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
