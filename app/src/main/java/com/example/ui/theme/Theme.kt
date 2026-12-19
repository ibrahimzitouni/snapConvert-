package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SnapLightColorScheme = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = PureWhite,
    primaryContainer = RoyalBlue,
    onPrimaryContainer = PureWhite,
    secondary = RoyalBlue,
    onSecondary = PureWhite,
    secondaryContainer = RoyalBlueSoft,
    onSecondaryContainer = MidnightNavy,
    tertiary = RoyalBlueLight,
    onTertiary = PureWhite,
    tertiaryContainer = SubtleSurface,
    onTertiaryContainer = MidnightNavy,
    error = CleanError,
    onError = PureWhite,
    errorContainer = CleanErrorContainer,
    onErrorContainer = OnCleanErrorContainer,
    background = PureWhite,
    onBackground = MidnightNavy,
    surface = PureWhite,
    onSurface = MidnightNavy,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = SlateBody,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = SoftCanvas,
    surfaceContainerHigh = SubtleSurface,
    surfaceContainerHighest = CardBorder,
    outline = SlateMuted,
    outlineVariant = CardBorder
)

val SnapConvertShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SnapConvertTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SnapLightColorScheme,
        typography = SnapConvertTypography,
        shapes = SnapConvertShapes,
        content = content
    )
}
