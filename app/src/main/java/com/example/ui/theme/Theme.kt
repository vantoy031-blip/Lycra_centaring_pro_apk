package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val IndustrialColorScheme = lightColorScheme(
    primary = IndNavy,
    onPrimary = IndIvoryBright,
    primaryContainer = IndSteelTint,
    onPrimaryContainer = IndNavy,
    secondary = IndSteelBlue,
    onSecondary = Color.White,
    secondaryContainer = IndAmberTint,
    onSecondaryContainer = IndAmberDark,
    tertiary = IndGreen,
    onTertiary = Color.White,
    tertiaryContainer = IndGreenTint,
    onTertiaryContainer = IndGreen,
    error = IndRed,
    onError = Color.White,
    errorContainer = IndRedTint,
    onErrorContainer = IndRedLip,
    background = IndIvory,
    onBackground = IndCharcoal,
    surface = IndIvoryBright,
    onSurface = IndCharcoal,
    surfaceVariant = IndIvoryDark,
    onSurfaceVariant = ClassicSlate,
    surfaceContainerLowest = IndIvoryBright,
    surfaceContainerLow = IndIvory,
    surfaceContainer = IndIvoryBright,
    surfaceContainerHigh = IndIvoryDark,
    surfaceContainerHighest = ClassicKeybed,
    outline = ClassicHairline,
    outlineVariant = IndSilverLight
)

// Sharp mechanical industrial shapes — zero pill/excessive rounding
val IndustrialShapes = Shapes(
    extraSmall = RoundedCornerShape(1.dp),
    small = RoundedCornerShape(2.dp),
    medium = CutCornerShape(4.dp),
    large = CutCornerShape(6.dp),
    extraLarge = CutCornerShape(8.dp)
)

@Composable
fun LycraCenteringTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IndustrialColorScheme,
        typography = AppTypography,
        shapes = IndustrialShapes,
        content = content
    )
}
