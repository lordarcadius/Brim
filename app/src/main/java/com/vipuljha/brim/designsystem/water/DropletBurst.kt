package com.vipuljha.brim.designsystem.water

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.designsystem.theme.BrimTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Drop(val angle: Float, val distance: Float, val radius: Float)

/**
 * Twelve droplets thrown outward from the centre when the goal is reached (DESIGN.md H6):
 * 24–56 dp out, fading within 700 ms, 300 ms after [key] changes. Draws outside its own bounds.
 */
@Composable
fun DropletBurst(key: Int, modifier: Modifier = Modifier, color: Color = BrimTheme.colors.accent) {
    if (BrimTheme.reducedMotion) return
    val progress = remember { Animatable(1f) }
    val drops = remember(key) {
        val random = Random(key)
        List(DROPS) { i ->
            Drop(
                angle = Math.toRadians(i * 360.0 / DROPS + random.nextDouble(-8.0, 8.0)).toFloat(),
                distance = 24f + random.nextFloat() * 32f,
                radius = 2.5f + random.nextFloat() * 2f
            )
        }
    }
    LaunchedEffect(key) {
        if (key == 0) return@LaunchedEffect
        delay(START_MILLIS)
        progress.snapTo(0f)
        progress.animateTo(1f, tween(DURATION_MILLIS, easing = FastOutSlowInEasing))
    }
    Canvas(modifier.size(1.dp)) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val centre = Offset(size.width / 2f, size.height / 2f)
        drops.forEach { drop ->
            val distance = drop.distance.dp.toPx() * p
            drawCircle(
                color = color.copy(alpha = color.alpha * (1f - p)),
                radius = drop.radius.dp.toPx() * (1f - 0.4f * p),
                center = centre + Offset(cos(drop.angle) * distance, sin(drop.angle) * distance)
            )
        }
    }
}

private const val DROPS = 12
private const val START_MILLIS = 300L
private const val DURATION_MILLIS = 700
