package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorElevatedHighest = androidx.compose.ui.graphics.Color(0xFF2E3444)

private val SonoraColorScheme = darkColorScheme(
    primary = CoralSignal,
    onPrimary = ObsidianVoid,
    primaryContainer = CoralGlow,
    onPrimaryContainer = CoralSoft,
    secondary = AmberGold,
    onSecondary = ObsidianVoid,
    secondaryContainer = SurfaceElevated3,
    onSecondaryContainer = MistText,
    tertiary = TealDownloaded,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = MistText,
    surface = SurfaceElevated1,
    onSurface = MistText,
    surfaceVariant = SurfaceElevated2,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = SurfaceElevated1,
    surfaceContainer = SurfaceElevated2,
    surfaceContainerHigh = SurfaceElevated3,
    surfaceContainerHighest = ColorElevatedHighest,
    outline = GlassStroke,
    outlineVariant = SubtleDivider,
    error = CrimsonError,
    onError = MistText,
)

val SonoraShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SonoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SonoraColorScheme,
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content,
    )
}
