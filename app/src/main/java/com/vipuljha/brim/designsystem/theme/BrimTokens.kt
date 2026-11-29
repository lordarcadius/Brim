package com.vipuljha.brim.designsystem.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** Corner radii from DESIGN.md §2.3. */
object BrimRadius {
    val xs = 4.dp
    val s = 10.dp
    val m = 12.dp
    val l = 16.dp
    val row = 20.dp
    val cardS = 22.dp
    val card = 24.dp
    val cardL = 28.dp
    val hero = 32.dp
}

object BrimShapes {
    val xs = RoundedCornerShape(BrimRadius.xs)
    val s = RoundedCornerShape(BrimRadius.s)
    val m = RoundedCornerShape(BrimRadius.m)
    val l = RoundedCornerShape(BrimRadius.l)
    val row = RoundedCornerShape(BrimRadius.row)
    val cardS = RoundedCornerShape(BrimRadius.cardS)
    val card = RoundedCornerShape(BrimRadius.card)
    val cardL = RoundedCornerShape(BrimRadius.cardL)
    val hero = RoundedCornerShape(BrimRadius.hero)
    val sheet = RoundedCornerShape(topStart = BrimRadius.hero, topEnd = BrimRadius.hero)
    val full = RoundedCornerShape(percent = 50)
}

/** Spacing scale from DESIGN.md §2.4. */
object BrimSpacing {
    val x2 = 2.dp
    val x4 = 4.dp
    val x6 = 6.dp
    val x8 = 8.dp
    val x10 = 10.dp
    val x12 = 12.dp
    val x14 = 14.dp
    val x16 = 16.dp
    val x20 = 20.dp
    val x24 = 24.dp
    val x32 = 32.dp
    val x48 = 48.dp

    /** Side gutter of every screen. */
    val gutter = 20.dp
    val section = 16.dp
    val touchTarget = 48.dp
}

/** A spring by damping ratio and stiffness, as in DESIGN.md §4.2. */
@Immutable
data class SpringToken(val damping: Float, val stiffness: Float) {
    fun <T> spec(visibilityThreshold: T? = null): SpringSpec<T> = spring(damping, stiffness, visibilityThreshold)
}

/** Motion tokens. The Design Lab can provide edited copies to tune the feel. */
@Immutable
data class BrimMotion(
    val spatialFast: SpringToken = SpringToken(0.9f, 1400f),
    val spatial: SpringToken = SpringToken(0.9f, 700f),
    val spatialSlow: SpringToken = SpringToken(0.9f, 300f),
    val water: SpringToken = SpringToken(0.8f, 200f),
    val pop: SpringToken = SpringToken(0.6f, 800f),
    val effectsFast: SpringToken = SpringToken(1f, 3800f),
    val effects: SpringToken = SpringToken(1f, 1600f),
    val effectsSlow: SpringToken = SpringToken(1f, 800f),
    val slosh: SpringToken = SpringToken(0.35f, 50f),
    val waveAmplitude: Dp = 4.dp,
    val wavePeriodMillis: Int = 6_000,
    val splashBoost: Float = 2.5f,
    val splashDecayMillis: Int = 900,
    val dropletCount: Int = 7,
    val dropletSpeed: Float = 220f,
    val dropletGravity: Float = 900f,
    val causticStrength: Float = 1f
)

/** One layer of a CSS-style shadow. */
@Immutable
data class ShadowLayer(val y: Dp, val blur: Dp, val color: Color)

object BrimElevation {
    fun card(colors: BrimColors): List<ShadowLayer> = if (colors.isDark) {
        listOf(
            ShadowLayer(1.dp, 2.dp, Color.Black.copy(alpha = 0.30f)),
            ShadowLayer(10.dp, 28.dp, Color.Black.copy(alpha = 0.35f))
        )
    } else {
        listOf(
            ShadowLayer(1.dp, 2.dp, colors.shadowTint.copy(alpha = 0.04f)),
            ShadowLayer(10.dp, 28.dp, colors.shadowTint.copy(alpha = 0.06f))
        )
    }

    fun button(colors: BrimColors): List<ShadowLayer> =
        listOf(ShadowLayer(8.dp, 20.dp, colors.buttonShadowTint.copy(alpha = if (colors.isDark) 0.35f else 0.28f)))

    fun segment(colors: BrimColors): List<ShadowLayer> =
        listOf(ShadowLayer(1.dp, 3.dp, colors.shadowTint.copy(alpha = if (colors.isDark) 0.45f else 0.12f)))

    fun sheet(colors: BrimColors): List<ShadowLayer> =
        listOf(ShadowLayer((-10).dp, 40.dp, colors.shadowTint.copy(alpha = if (colors.isDark) 0.5f else 0.18f)))

    val toast: List<ShadowLayer> = listOf(ShadowLayer(12.dp, 28.dp, Color.Black.copy(alpha = 0.30f)))
}

fun Modifier.brimShadow(shape: Shape, layers: List<ShadowLayer>): Modifier = layers.fold(this) { modifier, layer ->
    modifier.dropShadow(shape, Shadow(radius = layer.blur, color = layer.color, offset = DpOffset(0.dp, layer.y)))
}
