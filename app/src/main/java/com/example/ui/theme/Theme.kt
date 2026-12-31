package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MinecraftCyberDarkScheme = darkColorScheme(
    primary = NeonEmerald,
    onPrimary = OnEmeraldDark,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = NeonEmerald,
    secondary = ElectricCyan,
    onSecondary = OnCyanDark,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = ElectricCyan,
    tertiary = AmberWarn,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberWarn,
    error = CoralError,
    onError = ObsidianVoid,
    errorContainer = ErrorContainer,
    onErrorContainer = CoralError,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = CarbonSurface,
    onSurface = IceWhite,
    surfaceVariant = GlassPanel,
    onSurfaceVariant = MistGray,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = DeepSlate,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = ElevatedPanel,
    surfaceContainerHighest = HighestPanel,
    outline = BorderGlass,
    outlineVariant = SteelMuted
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MinecraftModConverterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MinecraftCyberDarkScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
