package com.example.crownsandcoffers.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CcColorScheme = darkColorScheme(
    primary = CcColors.Gold,
    onPrimary = CcColors.Canvas,
    secondary = CcColors.Crimson,
    onSecondary = CcColors.TextHigh,
    tertiary = CcColors.Parchment,
    onTertiary = CcColors.Ink,
    background = CcColors.Canvas,
    onBackground = CcColors.TextHigh,
    surface = CcColors.Canvas,
    onSurface = CcColors.TextHigh,
    surfaceVariant = CcColors.Panel,
    onSurfaceVariant = CcColors.TextMuted,
    surfaceContainer = CcColors.Panel,
    outline = CcColors.Hairline,
    outlineVariant = CcColors.Hairline,
    error = CcColors.Crimson,
    onError = CcColors.TextHigh,
)

private val CcShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),   // badges, chips, swatches
    medium = RoundedCornerShape(12.dp), // buttons, tiles
    large = RoundedCornerShape(16.dp),  // cards, sheets
    extraLarge = RoundedCornerShape(24.dp),
)

/** The game is dark-only by design, so there's no light scheme. */
@Composable
fun CrownsAndCoffersTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CcColorScheme,
        typography = CcTypography,
        shapes = CcShapes,
        content = content,
    )
}
