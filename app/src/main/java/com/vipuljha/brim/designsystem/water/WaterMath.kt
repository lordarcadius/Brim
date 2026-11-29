package com.vipuljha.brim.designsystem.water

import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.sin

/** The top band kept free of water so the big number always sits on glass (DESIGN.md §3.12). */
const val WATER_TEXT_ZONE_DP = 118f

/** Water deeper than this under the bottom text turns that text white. */
const val TEXT_ON_WATER_DP = 70f

/** Y of the resting water surface, measured from the top of a vessel of [height]. */
fun surfaceY(level: Float, height: Float, textZone: Float): Float =
    textZone + (height - textZone) * (1f - level.coerceIn(0f, 1f))

fun isTextOnWater(surfaceY: Float, height: Float): Boolean = height - surfaceY > TEXT_ON_WATER_DP

/**
 * Fills [path] with a wavy surface at [surface] that runs to [bottom].
 * Two sines per layer keep it from looking mechanical; [phase] drifts it over time.
 */
fun Path.wave(
    width: Float,
    surface: Float,
    bottom: Float,
    amplitude: Float,
    phase: Float,
    tilt: Float = 0f,
    steps: Int = 32
) {
    reset()
    val k = 2f * PI.toFloat() / width
    fun y(x: Float): Float {
        val tiltOffset = (x - width / 2f) * tilt
        return surface + tiltOffset +
            amplitude * sin(k * x + phase) +
            amplitude * 0.5f * sin(2.3f * k * x - 1.6f * phase)
    }
    moveTo(0f, y(0f))
    for (i in 1..steps) {
        val x = width * i / steps
        lineTo(x, y(x))
    }
    lineTo(width, bottom)
    lineTo(0f, bottom)
    close()
}
