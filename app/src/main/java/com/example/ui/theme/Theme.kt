package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SuperPlayDarkColorScheme = darkColorScheme(
    primary = SuperYellow,
    onPrimary = SuperOnYellow,
    primaryContainer = SuperYellowContainer,
    onPrimaryContainer = SuperYellowHover,
    secondary = SuperAmber,
    onSecondary = SuperOnYellow,
    secondaryContainer = SuperSurfaceElevated,
    onSecondaryContainer = SuperTextPrimary,
    tertiary = SuperCyan,
    onTertiary = SuperObsidian,
    background = SuperObsidian,
    onBackground = SuperTextPrimary,
    surface = SuperSurface,
    onSurface = SuperTextPrimary,
    surfaceVariant = SuperSurfaceElevated,
    onSurfaceVariant = SuperTextSecondary,
    surfaceContainerLowest = SuperObsidian,
    surfaceContainerLow = SuperSurface,
    surfaceContainer = SuperSurfaceElevated,
    surfaceContainerHigh = SuperSurfaceHighest,
    surfaceContainerHighest = SuperSurfaceHighest,
    outline = SuperOutline,
    outlineVariant = SuperSurfaceHighest,
    error = SuperRed,
    onError = SuperObsidian,
    errorContainer = SuperRedContainer,
    onErrorContainer = SuperRed
)

val SuperPlayShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SuperPlayTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SuperPlayDarkColorScheme,
        typography = SuperPlayTypography,
        shapes = SuperPlayShapes,
        content = content
    )
}
