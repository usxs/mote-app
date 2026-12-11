package com.usxs.mote.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val MoteAccent = Color(0xFF9B3520)
val MoteAccentDark = Color(0xFFEFA078)
val MoteCream = Color(0xFFFAF6F0)
val MoteCreamDark = Color(0xFF161513)
val MoteSerif = FontFamily.Serif

val LightBackground = Color(0xFFFAF6F0)
val LightCard = Color(0xFFFFFFFF)
val LightText = Color(0xFF1F1D1B)
val LightSecondary = Color(0xFF7A746C)
val LightSeparator = Color(0xFFEAE2D6)
val LightRaised = Color(0xFFF2ECE3)
val LightAccentSoft = Color(0xFFF5E6DC)
val LightAccent = MoteAccent
val MoteBackground = Brush.verticalGradient(listOf(LightBackground, Color(0xFFF3EDE3)))
val MoteCard = LightCard
val MoteText = LightText
val MoteSecondary = LightSecondary
val MoteSeparator = LightSeparator

val DarkBackground = Color(0xFF161513)
val DarkCard = Color(0xFF22201D)
val DarkText = Color(0xFFF4EFE6)
val DarkSecondary = Color(0xFF9C958B)
val DarkSeparator = Color(0xFF332F29)
val DarkRaised = Color(0xFF2B2824)
val DarkAccentSoft = Color(0xFF3A241D)

val MoteWarning = Color(0xFFC47A2C)
val MoteSuccess = Color(0xFF4E8B68)

private val LightColors = lightColorScheme(
    primary = MoteAccent,
    onPrimary = Color(0xFFFAF6F0),
    primaryContainer = LightAccentSoft,
    onPrimaryContainer = Color(0xFF3A0D04),
    background = LightBackground,
    onBackground = LightText,
    surface = LightCard,
    onSurface = LightText,
    surfaceVariant = LightRaised,
    onSurfaceVariant = LightSecondary,
    outline = LightSeparator,
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = MoteAccentDark,
    onPrimary = DarkBackground,
    primaryContainer = DarkAccentSoft,
    onPrimaryContainer = Color(0xFFFFDBCB),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkCard,
    onSurface = DarkText,
    surfaceVariant = DarkRaised,
    onSurfaceVariant = DarkSecondary,
    outline = DarkSeparator,
    error = Color(0xFFFFB4AB),
)

private val MoteShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val MoteTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = MoteSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 39.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = MoteSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = MoteSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = MoteSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
    ),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
    ),
)

@Composable
fun MoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = MoteTypography,
        shapes = MoteShapes,
        content = content,
    )
}
