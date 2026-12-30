package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PrimeDarkColorScheme = darkColorScheme(
    primary = AccentGreen,
    onPrimary = OnAccent,
    primaryContainer = AccentGreenSoft,
    onPrimaryContainer = AccentMint,
    secondary = AccentMint,
    onSecondary = OnAccent,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = InkPrimary,
    tertiary = StatusAmber,
    onTertiary = OnAccent,
    tertiaryContainer = StatusAmberSoft,
    onTertiaryContainer = StatusAmberText,
    background = CanvasDark,
    onBackground = InkPrimary,
    surface = SurfaceDark,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = CanvasDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = LineStrong,
    outline = LineStrong,
    outlineVariant = LineSubtle,
    error = StatusRed,
    onError = InkPrimary,
    errorContainer = StatusRedSoft,
    onErrorContainer = StatusRedText,
)

val PrimeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun PrimeFitnessTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PrimeDarkColorScheme,
        typography = PrimeTypography,
        shapes = PrimeShapes,
        content = content,
    )
}
