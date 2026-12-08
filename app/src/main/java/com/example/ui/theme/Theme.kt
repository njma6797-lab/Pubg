package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NegmDarkColorScheme = darkColorScheme(
    primary = SovereignGold,
    onPrimary = ObsidianBg,
    primaryContainer = GoldDark,
    onPrimaryContainer = TextPrimary,
    secondary = TacticalCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = GunmetalElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = CrimsonAlert,
    onTertiary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = GunmetalSurface,
    onSurface = TextPrimary,
    surfaceVariant = GunmetalElevated,
    onSurfaceVariant = TextSecondary,
    outline = TacticalBorder,
    error = CrimsonAlert,
    onError = TextPrimary,
)

private val NegmShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun NegmBattleTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NegmDarkColorScheme,
        typography = negmTypography(isArabic),
        shapes = NegmShapes,
        content = content,
    )
}
