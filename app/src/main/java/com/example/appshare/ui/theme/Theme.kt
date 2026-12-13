package com.example.appshare.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Deep Dark"),
    OLED("OLED Black")
}

private val DarkColorScheme = darkColorScheme(
    primary = NeutralDarkTextPrimary,
    secondary = NeutralDarkTextSecondary,
    tertiary = NeutralDarkFillSelected,
    background = NeutralDarkBackground,
    surface = NeutralDarkSurface1,
    surfaceVariant = NeutralDarkSurface2,
    onBackground = NeutralDarkTextPrimary,
    onSurface = NeutralDarkTextPrimary,
    onSurfaceVariant = NeutralDarkTextSecondary,
    outline = NeutralDarkBorder,
    error = DropDestructiveRed,
    scrim = Color.Black.copy(alpha = 0.85f)
)

private val LightColorScheme = lightColorScheme(
    primary = NeutralLightTextPrimary,
    secondary = NeutralLightTextSecondary,
    tertiary = NeutralLightFillSelected,
    background = NeutralLightBackground,
    surface = NeutralLightSurface1,
    surfaceVariant = NeutralLightSurface2,
    onBackground = NeutralLightTextPrimary,
    onSurface = NeutralLightTextPrimary,
    onSurfaceVariant = NeutralLightTextSecondary,
    outline = NeutralLightBorder,
    error = DropDestructiveRed,
    scrim = Color.Black.copy(alpha = 0.5f)
)

val DropShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AppShareTheme(
    themeMode: ThemeMode = ThemeMode.OLED,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()

    val colorScheme = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemInDark) DarkColorScheme else LightColorScheme
        ThemeMode.DARK -> DarkColorScheme
        ThemeMode.LIGHT -> LightColorScheme
        ThemeMode.OLED -> DarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DropShapes,
        content = content
    )
}
