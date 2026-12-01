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
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = SkyBlueContainer,
    onPrimaryContainer = OnSkyBlueContainer,
    secondary = SunGold,
    onSecondary = OnSunGoldContainer,
    secondaryContainer = SunGoldContainer,
    onSecondaryContainer = OnSunGoldContainer,
    tertiary = EmeraldPipe,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    error = CoralDanger,
    onError = Color.White,
    background = CreamSurface,
    onBackground = InkDark,
    surface = WarmCard,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = OutlineWarm
)

private val DarkColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = SkyBlueDark,
    onPrimaryContainer = Color.White,
    secondary = SunGold,
    onSecondary = OnSunGoldContainer,
    secondaryContainer = Color(0xFF4A3800),
    onSecondaryContainer = SunGoldContainer,
    tertiary = EmeraldPipe,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF1F4B00),
    onTertiaryContainer = EmeraldContainer,
    error = CoralDanger,
    onError = Color.White,
    background = DarkSurface,
    onBackground = LightInk,
    surface = DarkCard,
    onSurface = LightInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    outline = DarkOutline
)

val ArcadeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FlappyStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ArcadeShapes,
        content = content
    )
}
