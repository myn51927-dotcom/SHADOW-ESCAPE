package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowEscapeColorScheme = darkColorScheme(
    primary = DawnGold,
    onPrimary = DarkInk,
    primaryContainer = DeepAmber,
    onPrimaryContainer = BrightGold,
    secondary = CrimsonScarf,
    onSecondary = MoonWhite,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = SoftEmber,
    tertiary = StealthTeal,
    onTertiary = DarkInk,
    background = VoidObsidian,
    onBackground = MoonWhite,
    surface = NightSlate,
    onSurface = MoonWhite,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = AshGrey,
    outline = MistBorder,
    outlineVariant = NightSlate,
    error = SoftEmber,
    onError = DarkInk
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun ShadowEscapeTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShadowEscapeColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
