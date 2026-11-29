package com.vipuljha.brim.designsystem.water

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.vipuljha.brim.designsystem.components.GlassBox
import com.vipuljha.brim.designsystem.components.OpenSheets
import com.vipuljha.brim.designsystem.theme.BrimColors
import com.vipuljha.brim.designsystem.theme.BrimMotion
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random
import kotlinx.coroutines.flow.collectLatest

private const val CAUSTICS = """
    uniform float2 size;
    uniform float time;
    uniform float surface;
    half4 main(float2 p) {
        // Two slowly warped sine fields; light gathers where they cancel, like caustics on a pool floor.
        float2 uv = p / 110.0;
        float t = time * 0.16;
        float a = sin(uv.x * 2.1 + t + 1.3 * sin(uv.y * 1.6 + t * 0.7));
        float b = sin(uv.y * 2.4 - t * 0.6 + 1.3 * sin(uv.x * 1.8 - t * 0.5));
        float ridge = 1.0 - abs(a + b) * 0.5;
        float c = smoothstep(0.55, 1.0, ridge);
        float fade = clamp((p.y - surface) / 70.0, 0.0, 1.0) * (1.0 - clamp((p.y - surface) / (size.y * 1.2), 0.0, 0.6));
        float v = c * fade;
        return half4(v, v, v, v);
    }
"""

/** Soft light inside the water (H2). Only API 33+ has AGSL. */
private interface CausticsLayer {
    fun draw(scope: DrawScope, path: Path, surface: Float, seconds: Float, alpha: Float)
}

/** One caustics shader for the app's lifetime: compiling it each time Home opened cost frames. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object Caustics {
    val shared: CausticsLayer by lazy { AgslCaustics() }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AgslCaustics : CausticsLayer {
    private val shader = RuntimeShader(CAUSTICS)
    private val brush = ShaderBrush(shader)

    override fun draw(scope: DrawScope, path: Path, surface: Float, seconds: Float, alpha: Float) {
        shader.setFloatUniform("size", scope.size.width, scope.size.height)
        shader.setFloatUniform("time", seconds)
        shader.setFloatUniform("surface", surface)
        scope.drawPath(path, brush, alpha = alpha)
    }
}

/** Everything the water layers need for one frame. */
private class WaterFrame(initialLevel: Float) {
    val time = mutableLongStateOf(0L)
    val level = Animatable(initialLevel)
    val splashAt = mutableLongStateOf(Long.MIN_VALUE)
    val celebrateAt = mutableLongStateOf(Long.MIN_VALUE)
    var droplets: List<Droplet> = emptyList()
}

private data class Droplet(val x: Float, val vx: Float, val vy: Float, val radius: Float)

/**
 * Animated water inside a vessel shape. [level] is 0..1; it settles with the water spring.
 * Each new [splashKey] makes a log splash (H5); each new [celebrateKey] sweeps a light band (H6).
 */
@Composable
fun WaterLayers(
    level: Float,
    modifier: Modifier = Modifier,
    textZone: Dp = WATER_TEXT_ZONE_DP.dp,
    splashKey: Int = 0,
    celebrateKey: Int = 0,
    initialLevel: Float = level,
    deepBand: Dp = 112.dp,
    animate: Boolean = true,
    hold: Boolean = false
) {
    val colors = BrimTheme.colors
    val motion = BrimTheme.motion
    val reduced = BrimTheme.reducedMotion || LocalInspectionMode.current
    // Starts at the right level on the first frame; starting at 0 made the water flash empty or
    // rise from the bottom each time Home opened.
    val frame = remember { WaterFrame(initialLevel.coerceIn(0f, 1f)) }
    val context = LocalContext.current
    val powerSave = remember(context) { context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true }
    val sheetOpen = OpenSheets.any
    val moving = animate && !sheetOpen
    val tilt = rememberTilt(enabled = !reduced && !powerSave && moving)
    val shaderEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !reduced && !powerSave

    LaunchedEffect(level, reduced) {
        val target = level.coerceIn(0f, 1f)
        if (reduced) frame.level.snapTo(target) else frame.level.animateTo(target, motion.water.spec())
    }
    LaunchedEffect(splashKey) {
        if (splashKey != 0 && !reduced) {
            frame.splashAt.longValue = frame.time.longValue
            val random = Random(splashKey)
            frame.droplets = List(motion.dropletCount) {
                val angle = (random.nextFloat() - 0.5f) * 70f * (PI.toFloat() / 180f)
                val speed = motion.dropletSpeed * (0.8f + random.nextFloat() * 0.4f)
                Droplet(
                    x = 0.5f + (random.nextFloat() - 0.5f) * 0.17f,
                    vx = sin(angle) * speed,
                    vy = -cos(angle) * speed,
                    radius = 2.5f + random.nextFloat() * 1.5f
                )
            }
        }
    }
    LaunchedEffect(celebrateKey) {
        if (celebrateKey != 0 && !reduced) frame.celebrateAt.longValue = frame.time.longValue
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Waves hold still behind an open sheet and during transitions: they're covered or moving
    // anyway, and the frames go to the animation that matters. At most 60 updates a second, which
    // is plenty for a slow wave and halves the work on 120 Hz screens.
    LaunchedEffect(lifecycle, reduced, moving, hold) {
        if (reduced || !moving || hold) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameMillis {
                    if (it - last >= MIN_FRAME_MILLIS) {
                        last = it
                        frame.time.longValue = it
                    }
                }
            }
        }
    }

    val currentColors by rememberUpdatedState(colors)
    val currentMotion by rememberUpdatedState(motion)
    Box(
        modifier
            .fillMaxSize()
            // Its own layer: the water redraws every frame without re-recording the screen around it.
            .graphicsLayer()
            .drawWithCache {
                val back = Path()
                val front = Path()
                val caustics: CausticsLayer? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    shaderEnabled
                ) {
                    Caustics.shared
                } else {
                    null
                }
                onDrawBehind {
                    drawWater(
                        frame = frame,
                        colors = currentColors,
                        motion = currentMotion,
                        tilt = tilt.value,
                        textZone = textZone.toPx(),
                        deepBand = deepBand.toPx(),
                        back = back,
                        front = front,
                        caustics = caustics
                    )
                }
            }
    )
}

private fun DrawScope.drawWater(
    frame: WaterFrame,
    colors: BrimColors,
    motion: BrimMotion,
    tilt: Float,
    textZone: Float,
    deepBand: Float,
    back: Path,
    front: Path,
    caustics: CausticsLayer?
) {
    val now = frame.time.longValue
    val seconds = now / 1000f
    val surface = surfaceY(frame.level.value, size.height, textZone)
    val sinceSplash = (now - frame.splashAt.longValue).coerceAtLeast(0L)
    val energy = if (frame.splashAt.longValue ==
        Long.MIN_VALUE
    ) {
        0f
    } else {
        exp(-sinceSplash / motion.splashDecayMillis.toFloat())
    }
    val amplitude = motion.waveAmplitude.toPx() * (1f + (motion.splashBoost - 1f) * energy)
    val period = motion.wavePeriodMillis / 1000f
    val bottom = size.height + 40.dp.toPx()

    back.wave(
        size.width,
        surface - 8.dp.toPx(),
        bottom,
        amplitude * 1.2f,
        2f * PI.toFloat() * seconds / (period * 1.33f) + 1.9f,
        tilt
    )
    drawPath(back, colors.water1.copy(alpha = 0.35f))

    front.wave(size.width, surface, bottom, amplitude, 2f * PI.toFloat() * seconds / period, tilt)
    drawPath(
        front,
        Brush.verticalGradient(listOf(colors.water1, colors.water2, colors.water3), startY = surface, endY = bottom)
    )
    drawPath(
        front,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0f)),
            startY = surface,
            endY = surface + 32.dp.toPx()
        )
    )
    // The deep band goes on last, over the sheen and the back wave, so bottom text always sits on deep blue.
    if (deepBand > 0f) {
        val deep = Brush.verticalGradient(
            0f to colors.waterDeep.copy(alpha = 0f),
            0.43f to colors.waterDeep,
            1f to colors.waterDeep,
            startY = size.height - deepBand,
            endY = size.height
        )
        drawPath(back, deep)
        drawPath(front, deep)
    }

    caustics?.draw(this, front, surface, seconds, (if (colors.isDark) 0.06f else 0.05f) * motion.causticStrength)

    val sinceCelebrate = now - frame.celebrateAt.longValue
    if (frame.celebrateAt.longValue != Long.MIN_VALUE && sinceCelebrate in 250L..1150L) {
        val t = ((sinceCelebrate - 250L) / 900f).let { 1f - (1f - it) * (1f - it) * (1f - it) }
        val bandX = -size.width * 0.4f + t * size.width * 1.8f
        clipPath(front) {
            drawRect(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0f)),
                    start = Offset(bandX - 80.dp.toPx(), surface),
                    end = Offset(bandX + 80.dp.toPx(), size.height)
                )
            )
        }
    }

    if (frame.droplets.isNotEmpty() && frame.splashAt.longValue != Long.MIN_VALUE) {
        val t = sinceSplash / 1000f
        if (t < 0.7f) {
            frame.droplets.forEach { drop ->
                val x = drop.x * size.width + drop.vx.dp.toPx() * t
                val y = surface + drop.vy.dp.toPx() * t + 0.5f * motion.dropletGravity.dp.toPx() * t * t
                val life = t / 0.7f
                val alpha = if (life < 0.6f) 0.9f else 0.9f * (1f - (life - 0.6f) / 0.4f)
                if (y <=
                    surface + 2f
                ) {
                    drawCircle(colors.water1.copy(alpha = alpha), drop.radius.dp.toPx(), Offset(x, y))
                }
            }
        }
    }
}

/** How high the resting water stands in a vessel, so text over it can pick a readable color. */
@androidx.compose.runtime.Immutable
data class WaterDepth(val depth: Dp) {
    /** True when the water rises above a point [fromBottom] up from the vessel's bottom. */
    fun covers(fromBottom: Dp): Boolean = depth > fromBottom
}

/** The Home hero: glass card with water (DESIGN.md §3.12). Text goes in [content]. */
@Composable
fun WaterCard(
    level: Float,
    modifier: Modifier = Modifier,
    height: Dp = 320.dp,
    splashKey: Int = 0,
    celebrateKey: Int = 0,
    initialLevel: Float = level,
    animate: Boolean = true,
    hold: Boolean = false,
    content: @Composable BoxScope.(water: WaterDepth) -> Unit
) {
    GlassBox(modifier, shape = BrimShapes.hero) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val depth = maxHeight.value - surfaceY(level, maxHeight.value, WATER_TEXT_ZONE_DP)
            WaterLayers(
                level = level,
                splashKey = splashKey,
                celebrateKey = celebrateKey,
                initialLevel = initialLevel,
                animate = animate,
                hold = hold
            )
            content(WaterDepth(depth.dp))
        }
    }
}

/** The alert's round vessel (DESIGN.md §3.13). */
@Composable
fun WaterOrb(
    level: Float,
    modifier: Modifier = Modifier,
    size: Dp = 232.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val colors = BrimTheme.colors
    GlassBox(modifier.size(size), shape = BrimShapes.full) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(BrimShapes.full)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(BrimShapes.full)
            ) {
                WaterLayers(level = level, textZone = 0.dp, deepBand = size * 0.48f)
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val sheen = Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.55f),
                                Color.White.copy(alpha = 0f)
                            ),
                            center = Offset(this.size.width * 0.32f, this.size.height * 0.22f),
                            radius = this.size.width * 0.55f
                        )
                        onDrawBehind { drawCircle(sheen, radius = this.size.minDimension / 2f) }
                    }
            )
            content()
        }
    }
}

/** Device tilt as a surface slope, low-pass filtered and springy (DESIGN.md §4.4, H3). */
@Composable
private fun rememberTilt(enabled: Boolean): State<Float> {
    val slope = remember { mutableFloatStateOf(0f) }
    if (!enabled) return slope
    val context = LocalContext.current
    val motion = BrimTheme.motion
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val target = remember { mutableFloatStateOf(0f) }
    DisposableEffect(context, lifecycle) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val matrix = FloatArray(9)
        var filtered = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val angle = atan2(matrix[6], matrix[7]).coerceIn(-0.14f, 0.14f)
                filtered += 0.15f * (angle - filtered)
                // Sensor noise on a still phone would redraw the water forever; ignore tiny changes.
                val next = tan(-filtered)
                if (abs(next - target.floatValue) > TILT_DEADBAND) target.floatValue = next
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (sensor !=
                    null
                ) {
                    manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                }

                Lifecycle.Event.ON_PAUSE -> manager?.unregisterListener(listener)

                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            manager?.unregisterListener(listener)
        }
    }
    LaunchedEffect(Unit) {
        val spring = Animatable(0f)
        androidx.compose.runtime.snapshotFlow { target.floatValue }.collectLatest { value ->
            spring.animateTo(value, motion.slosh.spec()) { slope.floatValue = this.value }
        }
    }
    return slope
}

private const val MIN_FRAME_MILLIS = 15L
private const val TILT_DEADBAND = 0.003f
