package com.vipuljha.brim.directions

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipuljha.brim.R

enum class Direction(val title: String) {
    StillWater("Still Water"),
    DeepCurrent("Deep Current"),
    Lagoon("Lagoon")
}

@Immutable
data class WaterStyle(
    val back: Color,
    val shallow: Color,
    val deep: Color,
    val crest: Color,
    val caustic: Color,
    val amplitude: Dp,
    val wavelength: Dp,
    val layers: Int
)

@Immutable
data class DirectionExtras(
    val water: WaterStyle,
    val glass: Color,
    val onWater: Color,
    val numeral: TextStyle,
    val alertBackground: Brush
)

val LocalDirection = staticCompositionLocalOf<DirectionExtras> { error("No direction provided") }

@Composable
fun DirectionTheme(direction: Direction, dark: Boolean, content: @Composable () -> Unit) {
    val spec = when (direction) {
        Direction.StillWater -> stillWater(dark)
        Direction.DeepCurrent -> deepCurrent(dark)
        Direction.Lagoon -> lagoon(dark)
    }
    MaterialExpressiveTheme(
        colorScheme = spec.colors,
        motionScheme = MotionScheme.expressive(),
        typography = spec.typography
    ) {
        CompositionLocalProvider(LocalDirection provides spec.extras, content = content)
    }
}

private class Spec(val colors: ColorScheme, val typography: Typography, val extras: DirectionExtras)

private class Flex(val family: FontFamily, val weight: FontWeight)

private fun flex(weight: Int, width: Float = 100f, opticalSize: Float? = null): Flex {
    val axes = buildList {
        add(FontVariation.weight(weight))
        add(FontVariation.width(width))
        if (opticalSize != null) add(FontVariation.Setting("opsz", opticalSize))
    }
    val font = Font(
        R.font.roboto_flex,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(*axes.toTypedArray())
    )
    return Flex(FontFamily(font), FontWeight(weight))
}

private fun TextStyle.with(flex: Flex) = copy(fontFamily = flex.family, fontWeight = flex.weight)

private fun typography(display: Flex, headline: Flex, title: Flex, body: Flex, label: Flex): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.with(display),
        displayMedium = base.displayMedium.with(display),
        displaySmall = base.displaySmall.with(display),
        headlineLarge = base.headlineLarge.with(headline),
        headlineMedium = base.headlineMedium.with(headline),
        headlineSmall = base.headlineSmall.with(headline),
        titleLarge = base.titleLarge.with(title),
        titleMedium = base.titleMedium.with(title),
        titleSmall = base.titleSmall.with(title),
        bodyLarge = base.bodyLarge.with(body),
        bodyMedium = base.bodyMedium.with(body),
        bodySmall = base.bodySmall.with(body),
        labelLarge = base.labelLarge.with(label),
        labelMedium = base.labelMedium.with(label),
        labelSmall = base.labelSmall.with(label)
    )
}

// Calm and airy: pale aqua, white space, thin wide numerals.
private fun stillWater(dark: Boolean): Spec {
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFF82D3DD), onPrimary = Color(0xFF00363C),
            primaryContainer = Color(0xFF004F56), onPrimaryContainer = Color(0xFF9EEFF8),
            secondary = Color(0xFFB1CBCE), onSecondary = Color(0xFF1C3437),
            secondaryContainer = Color(0xFF2B4447), onSecondaryContainer = Color(0xFFCCE8EB),
            tertiary = Color(0xFFB4C8E9), onTertiary = Color(0xFF1D314C),
            tertiaryContainer = Color(0xFF344863), onTertiaryContainer = Color(0xFFD3E4FF),
            background = Color(0xFF0E1415), onBackground = Color(0xFFDEE4E5),
            surface = Color(0xFF0E1415), onSurface = Color(0xFFDEE4E5),
            surfaceVariant = Color(0xFF3F484A), onSurfaceVariant = Color(0xFFBFC8CA),
            surfaceContainerLowest = Color(0xFF090F10), surfaceContainerLow = Color(0xFF161D1E),
            surfaceContainer = Color(0xFF1A2122), surfaceContainerHigh = Color(0xFF252B2C),
            surfaceContainerHighest = Color(0xFF2F3637),
            outline = Color(0xFF899294), outlineVariant = Color(0xFF3F484A)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF006A73), onPrimary = Color.White,
            primaryContainer = Color(0xFF9EEFF8), onPrimaryContainer = Color(0xFF001F23),
            secondary = Color(0xFF4A6366), onSecondary = Color.White,
            secondaryContainer = Color(0xFFCCE8EB), onSecondaryContainer = Color(0xFF051F22),
            tertiary = Color(0xFF4C5F7C), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD3E4FF), onTertiaryContainer = Color(0xFF051C36),
            background = Color(0xFFF5FAFB), onBackground = Color(0xFF171D1E),
            surface = Color(0xFFF5FAFB), onSurface = Color(0xFF171D1E),
            surfaceVariant = Color(0xFFDBE4E6), onSurfaceVariant = Color(0xFF3F484A),
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEFF5F6),
            surfaceContainer = Color(0xFFE9EFF0), surfaceContainerHigh = Color(0xFFE3E9EA),
            surfaceContainerHighest = Color(0xFFDEE4E5),
            outline = Color(0xFF6F797A), outlineVariant = Color(0xFFBFC8CA)
        )
    }
    val water = if (dark) {
        WaterStyle(
            back = Color(0xFF124249),
            shallow = Color(0xFF3FB7C9),
            deep = Color(0xFF0A4C57),
            crest = Color(0x99BDF6FF),
            caustic = Color(0x4DBDF6FF),
            amplitude = 5.dp,
            wavelength = 180.dp,
            layers = 2
        )
    } else {
        WaterStyle(
            back = Color(0xFFC6F0F5),
            shallow = Color(0xFF8EE3EC),
            deep = Color(0xFF2AA9BC),
            crest = Color(0xCCFFFFFF),
            caustic = Color(0x59FFFFFF),
            amplitude = 5.dp,
            wavelength = 180.dp,
            layers = 2
        )
    }
    return Spec(
        colors = colors,
        typography = typography(
            display = flex(300, 112f, 96f),
            headline = flex(320, 108f, 48f),
            title = flex(480),
            body = flex(400),
            label = flex(520)
        ),
        extras = DirectionExtras(
            water = water,
            glass = if (dark) Color(0x66BDF6FF) else Color(0x4D006A73),
            onWater = if (dark) Color(0xFFE6FBFF) else Color.White,
            numeral = TextStyle(
                fontSize = 88.sp,
                lineHeight = 92.sp,
                letterSpacing = (-1).sp
            ).with(flex(200, 112f, 144f)),
            alertBackground = Brush.verticalGradient(
                if (dark) {
                    listOf(
                        Color(0xFF0B1A1D),
                        Color(0xFF0F3036)
                    )
                } else {
                    listOf(Color(0xFFF2FBFC), Color(0xFFBDEBF0))
                }
            )
        )
    )
}

// Immersive and bold: the screen is the vessel; deep ocean blues, sand, condensed heavy numerals.
private fun deepCurrent(dark: Boolean): Spec {
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFF5CF2FF), onPrimary = Color(0xFF00363B),
            primaryContainer = Color(0xFF00505A), onPrimaryContainer = Color(0xFF9CF4FF),
            secondary = Color(0xFF7CE6D2), onSecondary = Color(0xFF003731),
            secondaryContainer = Color(0xFF005047), onSecondaryContainer = Color(0xFF98F5E2),
            tertiary = Color(0xFFFFB870), onTertiary = Color(0xFF4A2800),
            tertiaryContainer = Color(0xFF6A3B00), onTertiaryContainer = Color(0xFFFFDCBE),
            background = Color(0xFF030B1A), onBackground = Color(0xFFDCE3F5),
            surface = Color(0xFF030B1A), onSurface = Color(0xFFDCE3F5),
            surfaceVariant = Color(0xFF2A3550), onSurfaceVariant = Color(0xFFA9B4C9),
            surfaceContainerLowest = Color(0xFF010612), surfaceContainerLow = Color(0xFF081223),
            surfaceContainer = Color(0xFF0B1628), surfaceContainerHigh = Color(0xFF14213A),
            surfaceContainerHighest = Color(0xFF1D2B46),
            outline = Color(0xFF75809A), outlineVariant = Color(0xFF2A3550)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF0050C8), onPrimary = Color.White,
            primaryContainer = Color(0xFFDAE2FF), onPrimaryContainer = Color(0xFF001847),
            secondary = Color(0xFF006B5F), onSecondary = Color.White,
            secondaryContainer = Color(0xFF74F8E2), onSecondaryContainer = Color(0xFF00201C),
            tertiary = Color(0xFF8B5000), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFDCBE), onTertiaryContainer = Color(0xFF2C1600),
            background = Color(0xFFFFF7EC), onBackground = Color(0xFF1D1B16),
            surface = Color(0xFFFFF7EC), onSurface = Color(0xFF1D1B16),
            surfaceVariant = Color(0xFFECE1CF), onSurfaceVariant = Color(0xFF4B4639),
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFCF2E6),
            surfaceContainer = Color(0xFFF6ECE0), surfaceContainerHigh = Color(0xFFF0E7DA),
            surfaceContainerHighest = Color(0xFFEAE1D5),
            outline = Color(0xFF7D7667), outlineVariant = Color(0xFFCFC6B4)
        )
    }
    val water = if (dark) {
        WaterStyle(
            back = Color(0xFF0A3F66),
            shallow = Color(0xFF0E6E9A),
            deep = Color(0xFF021B3F),
            crest = Color(0xAA5CF2FF),
            caustic = Color(0x665CF2FF),
            amplitude = 14.dp,
            wavelength = 260.dp,
            layers = 3
        )
    } else {
        WaterStyle(
            back = Color(0xFF9BE9F0),
            shallow = Color(0xFF33C9DE),
            deep = Color(0xFF0A5BD6),
            crest = Color(0xE6FFFFFF),
            caustic = Color(0x73FFFFFF),
            amplitude = 14.dp,
            wavelength = 260.dp,
            layers = 3
        )
    }
    return Spec(
        colors = colors,
        typography = typography(
            display = flex(820, 72f, 96f),
            headline = flex(780, 78f, 48f),
            title = flex(700, 88f),
            body = flex(440),
            label = flex(660, 92f)
        ),
        extras = DirectionExtras(
            water = water,
            glass = Color.Transparent,
            onWater = if (dark) Color(0xFFDCF7FF) else Color.White,
            numeral = TextStyle(
                fontSize = 128.sp,
                lineHeight = 128.sp,
                letterSpacing = (-3).sp
            ).with(flex(900, 58f, 144f)),
            alertBackground = Brush.verticalGradient(
                if (dark) {
                    listOf(
                        Color(0xFF030B1A),
                        Color(0xFF021B3F)
                    )
                } else {
                    listOf(Color(0xFFFFF7EC), Color(0xFFFFE9C9))
                }
            )
        )
    )
}

// Crafted and informative: lagoon teal with coral, tabular numerals, everything above the fold.
private fun lagoon(dark: Boolean): Spec {
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFF84D6C4), onPrimary = Color(0xFF003730),
            primaryContainer = Color(0xFF005046), onPrimaryContainer = Color(0xFFA1F2E0),
            secondary = Color(0xFFB1CCC5), onSecondary = Color(0xFF1C3530),
            secondaryContainer = Color(0xFF334B45), onSecondaryContainer = Color(0xFFCCE8E0),
            tertiary = Color(0xFFFFB59F), onTertiary = Color(0xFF5E1702),
            tertiaryContainer = Color(0xFF7F2A10), onTertiaryContainer = Color(0xFFFFDBD1),
            background = Color(0xFF101412), onBackground = Color(0xFFE0E3DF),
            surface = Color(0xFF101412), onSurface = Color(0xFFE0E3DF),
            surfaceVariant = Color(0xFF404944), onSurfaceVariant = Color(0xFFC0C9C4),
            surfaceContainerLowest = Color(0xFF0B0F0D), surfaceContainerLow = Color(0xFF181D1B),
            surfaceContainer = Color(0xFF1C211F), surfaceContainerHigh = Color(0xFF262B29),
            surfaceContainerHighest = Color(0xFF313634),
            outline = Color(0xFF8A938E), outlineVariant = Color(0xFF404944)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF006B5E), onPrimary = Color.White,
            primaryContainer = Color(0xFFA1F2E0), onPrimaryContainer = Color(0xFF00201B),
            secondary = Color(0xFF4A635D), onSecondary = Color.White,
            secondaryContainer = Color(0xFFCCE8E0), onSecondaryContainer = Color(0xFF06201B),
            tertiary = Color(0xFFA23F22), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFDBD1), onTertiaryContainer = Color(0xFF3B0900),
            background = Color(0xFFFBF8F3), onBackground = Color(0xFF1B1C19),
            surface = Color(0xFFFBF8F3), onSurface = Color(0xFF1B1C19),
            surfaceVariant = Color(0xFFE0E4DB), onSurfaceVariant = Color(0xFF444841),
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF6F3EE),
            surfaceContainer = Color(0xFFF0EDE8), surfaceContainerHigh = Color(0xFFEAE7E2),
            surfaceContainerHighest = Color(0xFFE4E2DD),
            outline = Color(0xFF747871), outlineVariant = Color(0xFFC4C8BF)
        )
    }
    val water = if (dark) {
        WaterStyle(
            back = Color(0xFF123E37),
            shallow = Color(0xFF2FB5A1),
            deep = Color(0xFF07473F),
            crest = Color(0x99B6FFF0),
            caustic = Color(0x4DB6FFF0),
            amplitude = 4.dp,
            wavelength = 90.dp,
            layers = 2
        )
    } else {
        WaterStyle(
            back = Color(0xFFC5F2E8),
            shallow = Color(0xFF6FDCC8),
            deep = Color(0xFF13998A),
            crest = Color(0xCCFFFFFF),
            caustic = Color(0x59FFFFFF),
            amplitude = 4.dp,
            wavelength = 90.dp,
            layers = 2
        )
    }
    return Spec(
        colors = colors,
        typography = typography(
            display = flex(600, 94f, 72f),
            headline = flex(620, 96f, 36f),
            title = flex(600),
            body = flex(400),
            label = flex(560, 96f)
        ),
        extras = DirectionExtras(
            water = water,
            glass = if (dark) Color(0x80B6FFF0) else Color(0x66006B5E),
            onWater = if (dark) Color(0xFFE6FFF9) else Color.White,
            numeral = TextStyle(
                fontSize = 52.sp,
                lineHeight = 56.sp,
                fontFeatureSettings = "tnum"
            ).with(flex(640, 92f, 72f)),
            alertBackground = Brush.verticalGradient(
                if (dark) {
                    listOf(
                        Color(0xFF0E2420),
                        Color(0xFF101412)
                    )
                } else {
                    listOf(Color(0xFFD8F3EC), Color(0xFFFBF8F3))
                }
            )
        )
    )
}
