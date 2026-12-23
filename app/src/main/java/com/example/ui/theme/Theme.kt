package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ClassicLightColorScheme = lightColorScheme(
    primary = ClassicBlue,
    onPrimary = Color.White,
    primaryContainer = ClassicBlueTint,
    onPrimaryContainer = ClassicBlue,
    secondary = SignalAmber,
    onSecondary = Color.White,
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmber,
    tertiary = SignalEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SignalEmeraldContainer,
    onTertiaryContainer = SignalEmerald,
    error = SignalCrimson,
    onError = Color.White,
    errorContainer = SignalCrimsonContainer,
    onErrorContainer = SignalCrimsonLip,
    background = ClassicCanvas,
    onBackground = ClassicInk,
    surface = ClassicSurface,
    onSurface = ClassicInk,
    surfaceVariant = ClassicSurfaceAlt,
    onSurfaceVariant = ClassicSlate,
    surfaceContainerLowest = ClassicSurface,
    surfaceContainerLow = ClassicCanvas,
    surfaceContainer = ClassicSurface,
    surfaceContainerHigh = ClassicSurfaceAlt,
    surfaceContainerHighest = ClassicKeybed,
    outline = ClassicHairline,
    outlineVariant = ClassicHairlineSubtle
)

val ClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun LycraCenteringTheme(
    content: @Composable () -> Unit
) {
    // Fresh, clean, classic light inspection suite for crisp factory daylight legibility
    MaterialTheme(
        colorScheme = ClassicLightColorScheme,
        typography = AppTypography,
        shapes = ClassicShapes,
        content = content
    )
}
