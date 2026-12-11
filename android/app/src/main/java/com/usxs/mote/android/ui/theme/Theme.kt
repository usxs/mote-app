package com.usxs.mote.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

val MoteAccent = Color(0xFF9B3520)
val MoteAccentDark = Color(0xFFEFA078)
val MoteCream = Color(0xFFF7F4EE)
val MoteCreamDark = Color(0xFF181614)

private val LightColors = lightColorScheme(
    primary = MoteAccent,
    onPrimary = Color(0xFFFAF6F0),
    primaryContainer = Color(0xFFF2D8CB),
    onPrimaryContainer = Color(0xFF3A0D04),
    background = MoteCream,
    onBackground = Color(0xFF1F1D1B),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF1F1D1B),
    surfaceVariant = Color(0xFFF2ECE3),
    onSurfaceVariant = Color(0xFF7A746C),
    outline = Color(0xFFDED5C8),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = MoteAccentDark,
    onPrimary = MoteCreamDark,
    primaryContainer = Color(0xFF4A1C10),
    onPrimaryContainer = Color(0xFFFFDBCB),
    background = MoteCreamDark,
    onBackground = Color(0xFFF4EFE6),
    surface = Color(0xFF211E1B),
    onSurface = Color(0xFFF4EFE6),
    surfaceVariant = Color(0xFF2B2824),
    onSurfaceVariant = Color(0xFFB9B0A4),
    outline = Color(0xFF3E3831),
    error = Color(0xFFFFB4AB),
)

private val MoteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography(),
        shapes = MoteShapes,
        content = content,
    )
}
