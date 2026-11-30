package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EditorialDarkColorScheme = darkColorScheme(
    primary = CrimsonVermilion,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainerDark,
    onPrimaryContainer = OnCrimsonContainerDark,
    secondary = AmberHighlight,
    onSecondary = InkObsidian,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = OnAmberContainerDark,
    tertiary = EmeraldCompleted,
    onTertiary = InkObsidian,
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    background = InkObsidian,
    onBackground = PaperOffWhite,
    surface = InkCharcoal,
    onSurface = PaperOffWhite,
    surfaceVariant = InkSlate,
    onSurfaceVariant = InkMutedText,
    surfaceContainerLowest = InkObsidian,
    surfaceContainerLow = InkCharcoal,
    surfaceContainer = InkSlate,
    surfaceContainerHigh = InkElevated,
    surfaceContainerHighest = InkBorder,
    outline = InkBorder,
    outlineVariant = InkSlate,
    error = Color(0xFFFF6B6B),
    onError = InkObsidian
)

private val EditorialLightColorScheme = lightColorScheme(
    primary = CrimsonLightPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainerLight,
    onPrimaryContainer = OnCrimsonContainerLight,
    secondary = AmberLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5CC),
    onSecondaryContainer = Color(0xFF3E1F00),
    tertiary = EmeraldLightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC8F5F0),
    onTertiaryContainer = Color(0xFF003732),
    background = PaperWarm,
    onBackground = InkLightText,
    surface = PaperSurface,
    onSurface = InkLightText,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkLightMuted,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = PaperWarm,
    surfaceContainer = PaperSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE7E2D8),
    surfaceContainerHighest = PaperOutline,
    outline = PaperOutline,
    outlineVariant = PaperSurfaceVariant,
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val KomikNusaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KomikNusaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EditorialDarkColorScheme else EditorialLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = KomikNusaShapes,
        content = content
    )
}
