package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NarhColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = OnCrimsonPrimary,
    primaryContainer = CrimsonPrimaryContainer,
    onPrimaryContainer = IceWhite,
    secondary = VioletSecondary,
    onSecondary = OnVioletSecondary,
    secondaryContainer = VioletSecondaryContainer,
    onSecondaryContainer = IceWhite,
    tertiary = AmberTertiary,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = MistMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceBright,
    outline = ObsidianOutline,
    outlineVariant = SlateDim,
    error = ErrorCoral,
    onError = ObsidianBg
)

private val NarhShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NarhTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NarhColorScheme,
        typography = NarhTypography,
        shapes = NarhShapes,
        content = content
    )
}
