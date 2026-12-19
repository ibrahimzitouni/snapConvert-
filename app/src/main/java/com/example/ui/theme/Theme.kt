package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AccentWhite,
    onPrimary = AccentWhiteInk,
    primaryContainer = AccentSoftContainer,
    onPrimaryContainer = AccentSoftInk,
    secondary = TextSecondaryDark,
    onSecondary = NeutralBackground,
    secondaryContainer = NeutralSurfaceHigh,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = TextPrimaryDark,
    onTertiary = AccentWhiteInk,
    tertiaryContainer = NeutralSurfaceHigh,
    onTertiaryContainer = TextPrimaryDark,
    error = MutedError,
    onError = AccentWhite,
    errorContainer = MutedErrorContainer,
    onErrorContainer = OnMutedErrorContainer,
    background = NeutralBackground,
    onBackground = TextPrimaryDark,
    surface = NeutralSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NeutralSurfaceContainer,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = NeutralBackground,
    surfaceContainerLow = NeutralSurfaceLow,
    surfaceContainer = NeutralSurfaceContainer,
    surfaceContainerHigh = NeutralSurfaceHigh,
    surfaceContainerHighest = NeutralSurfaceHighest,
    outline = NeutralOutline,
    outlineVariant = NeutralOutlineVariant
)

private val LightColorScheme = lightColorScheme(
    primary = AccentInk,
    onPrimary = AccentInkOn,
    primaryContainer = LightSurfaceHigh,
    onPrimaryContainer = TextPrimaryLight,
    secondary = TextSecondaryLight,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceContainer,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = AccentInk,
    onTertiary = AccentInkOn,
    tertiaryContainer = LightSurfaceHigh,
    onTertiaryContainer = TextPrimaryLight,
    error = MutedError,
    onError = AccentInkOn,
    errorContainer = MutedErrorContainer,
    onErrorContainer = OnMutedErrorContainer,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightOutline,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

val SnapConvertShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun SnapConvertTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SnapConvertTypography,
        shapes = SnapConvertShapes,
        content = content
    )
}
