package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LembaDarkColorScheme = darkColorScheme(
    primary = CrimsonNeon,
    onPrimary = PureWhite,
    primaryContainer = CrimsonDeep,
    onPrimaryContainer = PureWhite,
    secondary = CrimsonPulse,
    onSecondary = PureWhite,
    secondaryContainer = CarbonElevated,
    onSecondaryContainer = PureWhite,
    tertiary = AmberPending,
    onTertiary = PitchObsidian,
    background = PitchObsidian,
    onBackground = PureWhite,
    surface = CarbonSurface,
    onSurface = PureWhite,
    surfaceVariant = CarbonElevated,
    onSurfaceVariant = CoolSlate,
    surfaceContainerLowest = PitchObsidian,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = CarbonElevated,
    surfaceContainerHighest = ColorTokens.HighestSurface,
    outline = CarbonStroke,
    outlineVariant = ColorTokens.SubtleStroke,
    error = CrimsonRejected,
    onError = PureWhite
)

private object ColorTokens {
    val HighestSurface = androidx.compose.ui.graphics.Color(0xFF1F2330)
    val SubtleStroke = androidx.compose.ui.graphics.Color(0xFF1C1F2B)
}

val LembaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LembaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LembaDarkColorScheme,
        typography = LembaTypography,
        shapes = LembaShapes,
        content = content
    )
}
