package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val ClipWaveDarkColorScheme = darkColorScheme(
    primary = ClipWaveAccent,
    onPrimary = Color.White,
    primaryContainer = ClipWaveAccentDim,
    onPrimaryContainer = Color.White,
    secondary = ClipWaveCyan,
    onSecondary = Color(0xFF06161D),
    secondaryContainer = Color(0xFF173642),
    onSecondaryContainer = ClipWaveCyan,
    tertiary = ClipWavePink,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    outlineVariant = Color(0xFF282834),
    error = ClipWaveRed,
    onError = Color.White
)

private val ClipWaveLightColorScheme = lightColorScheme(
    primary = ClipWaveAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFECE7FF),
    onPrimaryContainer = Color(0xFF2B1887),
    secondary = Color(0xFF0098C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9F5FF),
    onSecondaryContainer = Color(0xFF003648),
    tertiary = ClipWavePink,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceElevated,
    outline = LightOutline,
    outlineVariant = Color(0xFFE4E2F0),
    error = ClipWaveRed,
    onError = Color.White
)

val ClipWaveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipWaveTheme(
    darkTheme: Boolean = true,
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ClipWaveDarkColorScheme else ClipWaveLightColorScheme
    val typography = clipWaveTypography(isArabic = isArabic)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = ClipWaveShapes,
        content = content
    )
}
