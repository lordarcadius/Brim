package com.vipuljha.brim.designsystem.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toIntSize
import androidx.core.content.ContextCompat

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

/** Draws [backdrop] blurred and slightly saturated behind this element, clipped to [shape]. */
fun Modifier.backdropBlur(backdrop: Backdrop?, shape: Shape, radius: Dp = 24.dp): Modifier =
    if (backdrop == null) this else this then BackdropBlurElement(backdrop, shape, radius)

private data class BackdropBlurElement(val backdrop: Backdrop, val shape: Shape, val radius: Dp) :
    ModifierNodeElement<BackdropBlurNode>() {
    override fun create() = BackdropBlurNode(backdrop, shape, radius)

    override fun update(node: BackdropBlurNode) {
        node.backdrop = backdrop
        node.shape = shape
        node.radius = radius
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "backdropBlur"
        properties["shape"] = shape
        properties["radius"] = radius
    }
}

private class BackdropBlurNode(var backdrop: Backdrop, var shape: Shape, var radius: Dp) :
    Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode {
    private var layer: GraphicsLayer? = null
    private var position = Offset.Zero

    override fun onAttach() {
        layer = requireGraphicsContext().createGraphicsLayer().apply {
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(SATURATION) })
        }
    }

    override fun onDetach() {
        layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        layer = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val now = coordinates.positionInWindow()
        if (now != position) {
            position = now
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val blur = layer
        if (blur != null && size.minDimension > 0f) {
            val px = radius.toPx()
            blur.renderEffect = BlurEffect(px, px, TileMode.Clamp)
            val offset = backdrop.origin - position
            blur.record(size.toIntSize()) { translate(offset.x, offset.y) { drawLayer(backdrop.layer) } }
            val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@draw)) }
            clipPath(outline) { drawLayer(blur) }
        }
        drawContent()
    }

    private companion object {
        const val SATURATION = 1.5f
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
    return !saver
}
