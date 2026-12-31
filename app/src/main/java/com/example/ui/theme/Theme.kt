package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val NadeemDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextPrimary,
    primaryContainer = VioletDark,
    onPrimaryContainer = LilacMist,
    secondary = LavenderGlow,
    onSecondary = ObsidianBackground,
    secondaryContainer = CardSurfaceElevated,
    onSecondaryContainer = SoftLavender,
    tertiary = MagentaWave,
    onTertiary = TextPrimary,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = DeepSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = DeepSurface,
    surfaceContainer = CardSurface,
    surfaceContainerHigh = CardSurfaceElevated,
    surfaceContainerHighest = BorderSubtle,
    outline = BorderSubtle,
    outlineVariant = BorderPurple,
    error = ErrorRose,
    onError = ObsidianBackground
)

val NadeemShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NadeemTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = NadeemDarkColorScheme,
            typography = NadeemTypography,
            shapes = NadeemShapes,
            content = content
        )
    }
}
