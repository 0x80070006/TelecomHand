package com.example.telecomhand.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val InkScheme = darkColorScheme(
    primary = Lagoon,
    onPrimary = Ink,
    primaryContainer = Color(0xFF123A44),
    onPrimaryContainer = TextPrimary,
    secondary = Raspberry,
    onSecondary = Ink,
    secondaryContainer = Surface3,
    onSecondaryContainer = TextPrimary,
    tertiary = Amber,
    onTertiary = Ink,
    background = Ink,
    onBackground = TextPrimary,
    surface = Ink,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = Ink,
    surfaceContainerLow = Surface1,
    surfaceContainer = Surface1,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Surface3,
    outline = Color(0xFF3A4458),
    outlineVariant = Hairline,
    error = Danger
)

private val HandleShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TelecomHandTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = InkScheme, typography = Typography, shapes = HandleShapes, content = content)
}
