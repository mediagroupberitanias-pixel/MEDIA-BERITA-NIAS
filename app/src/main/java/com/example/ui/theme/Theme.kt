package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NiasNavy900,
    onPrimary = Color.White,
    primaryContainer = NiasNavy50,
    onPrimaryContainer = NiasNavy900,
    secondary = NewsCrimson600,
    onSecondary = Color.White,
    secondaryContainer = NewsCrimsonSoft,
    onSecondaryContainer = NewsCrimson600,
    tertiary = NiasGold600,
    onTertiary = Color.White,
    tertiaryContainer = NiasGoldSoft,
    onTertiaryContainer = NiasNavy900,
    background = PaperBackground,
    onBackground = InkOnLight,
    surface = PaperSurface,
    onSurface = InkOnLight,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkMutedLight,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE7E4DC)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9AC0E6),
    onPrimary = NiasNavy900,
    primaryContainer = NiasNavy800,
    onPrimaryContainer = InkOnDark,
    secondary = LiveGlowRed,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF47151E),
    onSecondaryContainer = Color(0xFFFFB3BE),
    tertiary = NiasGold500,
    onTertiary = NiasNavy900,
    tertiaryContainer = Color(0xFF3E2E10),
    onTertiaryContainer = Color(0xFFF6D58E),
    background = StudioBackground,
    onBackground = InkOnDark,
    surface = StudioSurface,
    onSurface = InkOnDark,
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF212E3D)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BeritaNiasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
