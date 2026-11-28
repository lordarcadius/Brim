package com.vipuljha.brim.directions

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val TWO_PI = (2 * PI).toFloat()

// Classic iterative water caustics, tinted and output as premultiplied light to add over the water.
private const val CAUSTICS_AGSL = """
    uniform float cell;
    uniform float time;
    uniform half4 tint;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / cell;
        float2 p = uv * 6.28318 - 250.0;
        float2 i = p;
        float c = 1.0;
        float inten = 0.005;
        for (int n = 0; n < 5; n++) {
            float t = time * (1.0 - (3.5 / float(n + 1)));
            i = p + float2(cos(t - i.x) + sin(t + i.y), sin(t - i.y) + cos(t + i.x));
            c += 1.0 / length(float2(p.x / (sin(i.x + t) / inten), p.y / (cos(i.y + t) / inten)));
        }
        c /= 5.0;
        c = 1.17 - pow(c, 1.4);
        float v = clamp(pow(abs(c), 8.0), 0.0, 1.0);
        return half4(tint.rgb * v * tint.a, v * tint.a);
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class Caustics(tint: Color) {
    private val shader = RuntimeShader(CAUSTICS_AGSL).apply {
        setFloatUniform("tint", tint.red, tint.green, tint.blue, tint.alpha)
    }
    val brush = ShaderBrush(shader)

    fun update(cellPx: Float, time: Float) {
        shader.setFloatUniform("cell", cellPx)
        shader.setFloatUniform("time", time)
    }
}

@Composable
internal fun rememberCaustics(tint: Color): Caustics? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    remember(tint) { Caustics(tint) }
} else {
    null
}

@Composable
internal fun rememberWavePhase(periodMillis: Int): State<Float> = rememberInfiniteTransition(label = "water")
    .animateFloat(
        initialValue = 0f,
        targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = LinearEasing)),
        label = "phase"
    )

internal class WaterPainter(private val style: WaterStyle, density: Density) {
    private val amplitude = with(density) { style.amplitude.toPx() }
    private val wavelength = with(density) { style.wavelength.toPx() }
    private val crestWidth = with(density) { 1.5.dp.toPx() }
    private val causticCell = with(density) { 170.dp.toPx() }
    private val layers = List(style.layers) { Path() }
    private val crest = Path()

    val frontWave: Path get() = layers.last()

    fun waterline(bounds: Rect, level: Float) = bounds.bottom - bounds.height * level

    /**
     * - Back layers sit slightly higher, move slower and are flat-coloured.
     * - The front layer gets a depth gradient, a crest highlight and caustics.
     */
    fun DrawScope.drawWater(bounds: Rect, level: Float, phase: Float, caustics: Caustics?) {
        val waterline = waterline(bounds, level)
        val count = style.layers
        for (index in 0 until count) {
            val depth = if (count == 1) 1f else index / (count - 1f)
            val line = waterline - amplitude * 0.7f * (count - 1 - index)
            val amp = amplitude * (0.65f + 0.35f * depth)
            val length = wavelength * (1.35f - 0.35f * depth)
            val shift = phase * (0.7f + 0.3f * depth) + index * 1.9f
            val path = layers[index]
            path.wave(bounds, line, amp, length, shift)
            if (index == count - 1) {
                drawPath(
                    path,
                    Brush.verticalGradient(
                        listOf(style.shallow, style.deep),
                        startY = line - amp,
                        endY = bounds.bottom
                    )
                )
                crest.crest(bounds, line, amp, length, shift)
                drawPath(crest, style.crest, style = Stroke(width = crestWidth, cap = StrokeCap.Round))
                if (caustics != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // The pattern is a rigid lattice at t = 0, so start mid-flow.
                    caustics.update(causticCell, phase + 23.7f)
                    drawPath(path, caustics.brush, blendMode = BlendMode.Plus)
                }
            } else {
                drawPath(path, style.back.copy(alpha = 0.5f + 0.4f * depth))
            }
        }
    }

    private fun y(x: Float, line: Float, amp: Float, length: Float, shift: Float) =
        line + amp * sin(TWO_PI * x / length + shift)

    private fun Path.wave(bounds: Rect, line: Float, amp: Float, length: Float, shift: Float) {
        rewind()
        moveTo(bounds.left, bounds.bottom)
        var x = bounds.left
        while (x < bounds.right) {
            lineTo(x, y(x, line, amp, length, shift))
            x += 4f
        }
        lineTo(bounds.right, y(bounds.right, line, amp, length, shift))
        lineTo(bounds.right, bounds.bottom)
        close()
    }

    private fun Path.crest(bounds: Rect, line: Float, amp: Float, length: Float, shift: Float) {
        rewind()
        moveTo(bounds.left, y(bounds.left, line, amp, length, shift))
        var x = bounds.left
        while (x < bounds.right) {
            lineTo(x, y(x, line, amp, length, shift))
            x += 4f
        }
    }
}

private fun tumbler(r: Rect, taper: Float, radius: Float, closed: Boolean) = Path().apply {
    val inset = r.width * taper
    val sideInsetAtCorner = inset * (r.height - radius) / r.height
    moveTo(r.left, r.top)
    lineTo(r.left + sideInsetAtCorner, r.bottom - radius)
    quadraticTo(r.left + inset, r.bottom, r.left + inset + radius, r.bottom)
    lineTo(r.right - inset - radius, r.bottom)
    quadraticTo(r.right - inset, r.bottom, r.right - sideInsetAtCorner, r.bottom - radius)
    lineTo(r.right, r.top)
    if (closed) close()
}

@Composable
internal fun TumblerGlass(level: Float, modifier: Modifier = Modifier) {
    val extras = LocalDirection.current
    val phase by rememberWavePhase(7000)
    val caustics = rememberCaustics(extras.water.caustic)
    Spacer(
        modifier.drawWithCache {
            val painter = WaterPainter(extras.water, this)
            val wall = 3.dp.toPx()
            val base = 16.dp.toPx()
            val radius = 22.dp.toPx()
            val outer = Rect(Offset.Zero, size)
            val inner = Rect(wall * 1.6f, wall, size.width - wall * 1.6f, size.height - base)
            val outline = tumbler(outer, 0.1f, radius, closed = false)
            val glass = tumbler(outer, 0.1f, radius, closed = true)
            val cavity = tumbler(inner, 0.1f, radius - wall, closed = true)
            onDrawBehind {
                drawPath(glass, extras.glass.copy(alpha = extras.glass.alpha * 0.35f))
                clipPath(cavity) { with(painter) { drawWater(inner, level, phase, caustics) } }
                drawPath(outline, extras.glass, style = Stroke(width = wall, cap = StrokeCap.Round))
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(size.width * 0.13f, size.height * 0.07f),
                    size = Size(wall * 1.5f, size.height * 0.55f),
                    cornerRadius = CornerRadius(wall)
                )
            }
        }
    )
}

@Composable
internal fun OrbFlask(level: Float, modifier: Modifier = Modifier) {
    val extras = LocalDirection.current
    val phase by rememberWavePhase(5000)
    val caustics = rememberCaustics(extras.water.caustic)
    Spacer(
        modifier.drawWithCache {
            val painter = WaterPainter(extras.water, this)
            val wall = 3.dp.toPx()
            val radius = min(size.width / 2f, size.height * 0.4f)
            val center = Offset(size.width / 2f, size.height - radius)
            val neckWidth = radius * 0.46f
            val neckTop = center.y - radius * 1.45f
            val body = Path().apply { addOval(Rect(center, radius)) }
            val neck = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        Rect(center.x - neckWidth / 2, neckTop, center.x + neckWidth / 2, center.y - radius * 0.6f),
                        CornerRadius(wall * 2)
                    )
                )
            }
            val outline = Path.combine(PathOperation.Union, body, neck)
            val cavityRect = Rect(center, radius - wall * 1.5f)
            val cavity = Path().apply { addOval(cavityRect) }
            onDrawBehind {
                drawPath(outline, extras.glass.copy(alpha = extras.glass.alpha * 0.3f))
                clipPath(cavity) { with(painter) { drawWater(cavityRect, level, phase, caustics) } }
                drawPath(outline, extras.glass, style = Stroke(width = wall))
                drawArc(
                    color = Color.White.copy(alpha = 0.5f),
                    startAngle = 200f,
                    sweepAngle = 50f,
                    useCenter = false,
                    topLeft = center - Offset(radius * 0.72f, radius * 0.72f),
                    size = Size(radius * 1.44f, radius * 1.44f),
                    style = Stroke(width = wall * 1.4f, cap = StrokeCap.Round)
                )
            }
        }
    )
}

private val bubbles = listOf(
    Triple(0.12f, 0.30f, 6f),
    Triple(0.84f, 0.18f, 4f),
    Triple(0.70f, 0.52f, 9f),
    Triple(0.24f, 0.68f, 5f),
    Triple(0.08f, 0.9f, 7f),
    Triple(0.92f, 0.74f, 3f),
    Triple(0.38f, 0.44f, 3f),
    Triple(0.62f, 0.32f, 4f)
)

@Composable
internal fun FullScreenWater(
    level: Float,
    modifier: Modifier = Modifier,
    overlay: (DrawScope.(frontWave: Path, waterline: Float) -> Unit)? = null
) {
    val extras = LocalDirection.current
    val phase by rememberWavePhase(9000)
    val caustics = rememberCaustics(extras.water.caustic)
    Spacer(
        modifier.drawWithCache {
            val painter = WaterPainter(extras.water, this)
            val bounds = Rect(Offset.Zero, size)
            val bubbleStroke = Stroke(width = 1.2.dp.toPx())
            onDrawBehind {
                with(painter) { drawWater(bounds, level, phase, caustics) }
                val waterline = painter.waterline(bounds, level)
                val top = waterline + extras.water.amplitude.toPx() * 2
                bubbles.forEach { (fx, fy, r) ->
                    val c = Offset(size.width * fx, top + (size.height - top) * fy)
                    drawCircle(extras.water.crest.copy(alpha = 0.12f), r.dp.toPx(), c)
                    drawCircle(extras.water.crest.copy(alpha = 0.55f), r.dp.toPx(), c, style = bubbleStroke)
                }
                overlay?.invoke(this, painter.frontWave, waterline)
            }
        }
    )
}
