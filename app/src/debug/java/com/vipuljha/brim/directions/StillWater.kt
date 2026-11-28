package com.vipuljha.brim.directions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R

@Composable
fun StillWaterHome(day: SampleDay, modifier: Modifier = Modifier) {
    val numeral = LocalDirection.current.numeral
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Good afternoon", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Surface(shape = CircleShape, color = colors.surfaceContainerHigh) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(painterResource(R.drawable.ic_schedule), null, Modifier.size(18.dp), tint = colors.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Next sip in ${day.nextReminderMinutes} min", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            TumblerGlass(day.progress, Modifier.fillMaxHeight(0.84f).aspectRatio(0.68f))
        }
        Text(day.intakeLabel, style = numeral, color = colors.onSurface)
        Text(
            "of ${day.goalLabel} ml today",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {},
            shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
            contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
            modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight)
        ) {
            Icon(painterResource(R.drawable.ic_add), null)
            Spacer(Modifier.width(8.dp))
            Text("${day.glassLabel} ml", style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight))
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            day.quickAdd.forEach { SuggestionChip(onClick = {}, label = { Text("$it ml") }) }
            SuggestionChip(onClick = {}, label = { Text("Custom") })
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun StillWaterAlert(alert: SampleAlert, modifier: Modifier = Modifier) {
    val extras = LocalDirection.current
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().background(extras.alertBackground)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(48.dp))
            Text(alert.time, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                "Time for a sip",
                style = MaterialTheme.typography.displaySmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(alert.progressLine, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                TumblerGlass(alert.progress, Modifier.fillMaxHeight(0.74f).aspectRatio(0.68f))
            }
            Button(
                onClick = {},
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.LargeContainerHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.LargeContainerHeight),
                modifier = Modifier.fillMaxWidth().height(ButtonDefaults.LargeContainerHeight)
            ) {
                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Text("I drank", style = ButtonDefaults.textStyleFor(ButtonDefaults.LargeContainerHeight))
            }
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(
                onClick = {},
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight)
            ) {
                Icon(painterResource(R.drawable.ic_snooze), null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Later · ${alert.defaultSnooze} min",
                    style = ButtonDefaults.textStyleFor(ButtonDefaults.MediumContainerHeight)
                )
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
            Spacer(Modifier.height(24.dp))
        }
    }
}
