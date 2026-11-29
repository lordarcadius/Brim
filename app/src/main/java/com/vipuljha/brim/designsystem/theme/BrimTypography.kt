package com.vipuljha.brim.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.vipuljha.brim.R

private val InterWeights = listOf(300, 400, 500, 550, 600, 650, 700)

private fun interFamily(opticalSize: Float): FontFamily = FontFamily(
    InterWeights.map { weight ->
        Font(
            resId = R.font.inter_variable,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.Setting("opsz", opticalSize)
            )
        )
    }
)

/** Inter tuned for body sizes. */
val InterText: FontFamily = interFamily(opticalSize = 14f)

/** Inter tuned for 20 sp and up (DESIGN.md §2.2). */
val InterDisplay: FontFamily = interFamily(opticalSize = 32f)

private const val TABULAR = "tnum"

private val Trim = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun style(
    size: Int,
    lineHeight: Int,
    weight: Int,
    tracking: Float = 0f,
    display: Boolean = size >= 20,
    tabular: Boolean = false
) = TextStyle(
    fontFamily = if (display) InterDisplay else InterText,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.em,
    fontFeatureSettings = if (tabular) TABULAR else null,
    lineHeightStyle = Trim
)

/** Type roles from DESIGN.md §2.2. */
@Immutable
data class BrimTypography(
    val display: TextStyle = style(60, 60, 650, -0.04f, tabular = true),
    val amount: TextStyle = style(56, 56, 650, -0.04f, tabular = true),
    val stat: TextStyle = style(34, 40, 650, -0.03f, tabular = true),
    val title1: TextStyle = style(30, 36, 650, -0.03f),
    val title2: TextStyle = style(28, 34, 650, -0.025f),
    val title3: TextStyle = style(22, 28, 650, -0.02f, tabular = true),
    val headline: TextStyle = style(20, 26, 650, -0.02f),
    val heading: TextStyle = style(17, 22, 650),
    val button: TextStyle = style(17, 22, 600),
    val option: TextStyle = style(16, 22, 650),
    val rowTitle: TextStyle = style(15, 20, 650),
    val body: TextStyle = style(15, 22, 400),
    val bodyStrong: TextStyle = style(15, 20, 600),
    val callout: TextStyle = style(14, 20, 400),
    val label: TextStyle = style(14, 20, 550),
    val caption: TextStyle = style(13, 18, 500),
    val captionStrong: TextStyle = style(13, 18, 600),
    val section: TextStyle = style(13, 18, 650),
    val micro: TextStyle = style(12, 16, 500),
    val tag: TextStyle = style(11, 14, 600, 0.01f)
)

/** Clock and amount digits that change in place keep a fixed width. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TABULAR)
