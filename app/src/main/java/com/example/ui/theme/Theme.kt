package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SantaDarkColorScheme = darkColorScheme(
    primary = SantaCrimson,
    onPrimary = SnowWhite,
    primaryContainer = SantaCrimsonContainer,
    onPrimaryContainer = SnowWhite,
    secondary = HearthGold,
    onSecondary = PolarMidnight,
    secondaryContainer = HearthGoldContainer,
    onSecondaryContainer = HearthGoldSoft,
    tertiary = PineEmerald,
    onTertiary = SnowWhite,
    tertiaryContainer = PineEmeraldContainer,
    onTertiaryContainer = SnowWhite,
    background = PolarMidnight,
    onBackground = SnowWhite,
    surface = PolarDeepBlue,
    onSurface = SnowWhite,
    surfaceVariant = PolarCardSurface,
    onSurfaceVariant = FrostTextSecondary,
    surfaceContainerHigh = PolarCardElevated,
    outline = FrostBorder,
    error = ErrorRose,
    onError = PolarMidnight,
    errorContainer = ErrorRoseContainer,
    onErrorContainer = SnowWhite
)

private val SantaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun SantaCallTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SantaDarkColorScheme,
        typography = SantaTypography,
        shapes = SantaShapes,
        content = content
    )
}
