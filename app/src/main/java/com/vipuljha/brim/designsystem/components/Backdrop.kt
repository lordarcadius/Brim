package com.vipuljha.brim.designsystem.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import androidx.core.content.ContextCompat
import java.util.function.Consumer
import kotlin.math.ceil

/**
 * The screen, background included, recorded so glass surfaces above it can blur what's behind
 * them (DESIGN.md §2). Null when blur is off: battery saver, or Robolectric screenshots.
 */
@Stable
class Backdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberBackdrop(): Backdrop? {
    val layer = rememberGraphicsLayer()
    val backdrop = remember(layer) { Backdrop(layer) }
    return if (rememberBlurAvailable()) backdrop else null
}

/** Records this element's drawing into [backdrop] and draws it as usual. */
fun Modifier.backdropSource(backdrop: Backdrop?): Modifier = if (backdrop == null) {
    this
} else {
    onGloballyPositioned { backdrop.origin = it.positionInWindow() }
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }
}

/**
 * Draws [backdrop] behind this element through Compose's native [BlurRadiusSpec]: uniform for glass
 * surfaces, or a gradient for progressive edges. Slightly saturated, clipped to [shape].
 */
fun Modifier.backdropBlur(
    backdrop: Backdrop?,
    shape: Shape = RectangleShape,
    blur: BlurRadiusSpec = BlurRadiusSpec.uniform(24.dp),
    fade: Brush? = null
): Modifier = if (backdrop == null) this else this then BackdropBlurElement(backdrop, shape, blur, fade)

private data class BackdropBlurElement(
    val backdrop: Backdrop,
    val shape: Shape,
    val blur: BlurRadiusSpec,
    val fade: Brush?
) : ModifierNodeElement<BackdropBlurNode>() {
    override fun create() = BackdropBlurNode(backdrop, shape, blur, fade)

    override fun update(node: BackdropBlurNode) {
        node.backdrop = backdrop
        node.shape = shape
        node.blur = blur
        node.fade = fade
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "backdropBlur"
        properties["shape"] = shape
        properties["blur"] = blur
    }
}

private class BackdropBlurNode(var backdrop: Backdrop, var shape: Shape, var blur: BlurRadiusSpec, var fade: Brush?) :
    Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode {
    private var blurLayer: GraphicsLayer? = null
    private var position = Offset.Zero

    override fun onAttach() {
        blurLayer = requireGraphicsContext().createGraphicsLayer().apply {
            // Only what's under this surface gets drawn into it, not the whole screen.
            clip = true
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(SATURATION) })
        }
    }

    override fun onDetach() {
        blurLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        blurLayer = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val now = coordinates.positionInWindow()
        if (now != position) {
            position = now
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val layer = blurLayer
        if (layer != null && size.minDimension > 0f) {
            // Blur at a quarter of the resolution and scale up: a sixteenth of the pixels for the same
            // look at these radii. Blurring every scroll frame at full size cost visible frames.
            val small = Size(ceil(size.width / DOWNSAMPLE), ceil(size.height / DOWNSAMPLE))
            layer.renderEffect =
                blur.createRenderEffect(small, Density(density / DOWNSAMPLE, fontScale), TileMode.Clamp)
            layer.pivotOffset = Offset.Zero
            layer.scaleX = DOWNSAMPLE
            layer.scaleY = DOWNSAMPLE
            val offset = backdrop.origin - position
            layer.record(small.toIntSize()) {
                scale(1f / DOWNSAMPLE, 1f / DOWNSAMPLE, pivot = Offset.Zero) {
                    translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
                }
            }
            val mask = fade
            if (mask == null) {
                val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@draw)) }
                clipPath(outline) { drawLayer(layer) }
            } else {
                // Fades the blurred copy out toward the content, so the low-resolution copy never
                // sits over sharp text where the blur should be nearly zero.
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(size.toRect(), Paint())
                    drawLayer(layer)
                    drawRect(mask, blendMode = BlendMode.DstIn)
                    canvas.restore()
                }
            }
        }
        drawContent()
    }

    private companion object {
        const val SATURATION = 1.5f
        const val DOWNSAMPLE = 4f
    }
}

@Composable
private fun rememberBlurAvailable(): Boolean {
    if (Build.FINGERPRINT == "robolectric") return false
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(PowerManager::class.java) }
    var saver by remember { mutableStateOf(power?.isPowerSaveMode == true) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                saver = power?.isPowerSaveMode == true
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    // Android turns blurs off on phones that can't afford them (and when hot, or by a developer
    // setting); Brim follows the same switch.
    val windows = remember(context) { context.getSystemService(WindowManager::class.java) }
    var systemBlur by remember { mutableStateOf(windows?.isCrossWindowBlurEnabled != false) }
    DisposableEffect(windows) {
        val listener = Consumer<Boolean> { enabled -> systemBlur = enabled }
        windows?.addCrossWindowBlurEnabledListener(listener)
        onDispose { windows?.removeCrossWindowBlurEnabledListener(listener) }
    }
    return !saver && systemBlur
}
