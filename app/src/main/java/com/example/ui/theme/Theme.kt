package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VirtualDarkColorScheme = darkColorScheme(
    primary = OsCyanPrimary,
    onPrimary = OsOnCyanPrimary,
    primaryContainer = OsCyanContainer,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = OsIndigoSecondary,
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = OsIndigoContainer,
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = OsEmeraldTertiary,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = OsEmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = OsBackgroundDark,
    onBackground = OsTextPrimaryDark,
    surface = OsSurfaceDark,
    onSurface = OsTextPrimaryDark,
    surfaceVariant = OsSurfaceVariantDark,
    onSurfaceVariant = OsTextSecondaryDark,
    surfaceContainerHigh = OsSurfaceHighDark,
    outline = OsBorderDark,
    error = OsRoseError,
    errorContainer = OsRoseContainer,
    onErrorContainer = Color(0xFFFECDD3)
)

private val VirtualLightColorScheme = lightColorScheme(
    primary = OsCyanPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = OsCyanContainerLight,
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = OsIndigoSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = OsEmeraldTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF065F46),
    background = OsBackgroundLight,
    onBackground = OsTextPrimaryLight,
    surface = OsSurfaceLight,
    onSurface = OsTextPrimaryLight,
    surfaceVariant = OsSurfaceVariantLight,
    onSurfaceVariant = OsTextSecondaryLight,
    outline = OsBorderLight,
    error = Color(0xFFE11D48),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

val VirtualOsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VirtualOsTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VirtualDarkColorScheme else VirtualLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VirtualOsTypography,
        shapes = VirtualOsShapes,
        content = content
    )
}
