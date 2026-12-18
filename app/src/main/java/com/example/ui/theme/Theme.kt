package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowRiftColorScheme = darkColorScheme(
    primary = RunicEmerald,
    onPrimary = ObsidianDeep,
    primaryContainer = RunicEmeraldContainer,
    onPrimaryContainer = RunicEmerald,
    secondary = RunicAmber,
    onSecondary = ObsidianDeep,
    secondaryContainer = RunicAmberContainer,
    onSecondaryContainer = RunicAmberBright,
    tertiary = ShadowViolet,
    onTertiary = ObsidianDeep,
    tertiaryContainer = ShadowVioletContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianDeep,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = ImpactCrimson,
    onError = TextPrimary,
    errorContainer = ImpactCrimsonContainer,
    onErrorContainer = ImpactCrimson
)

val ShadowRiftShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ShadowRiftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShadowRiftColorScheme,
        typography = Typography,
        shapes = ShadowRiftShapes,
        content = content
    )
}
