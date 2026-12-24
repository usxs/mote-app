package com.usxs.mote.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usxs.mote.android.R

val MoteAccent = Color(0xFF9B3520)
val MoteAccentDark = Color(0xFFEFA078)
val MoteCream = Color(0xFFFAF6F0)
val MoteCreamDark = Color(0xFF161513)
val MoteDisplay = FontFamily(Font(R.font.smiley_sans_oblique, FontWeight.Normal))

// Legacy light aliases are kept for the QR scanner and any small shared widget.
val LightBackground = Color(0xFFFAF6F0)
val LightCard = Color(0xFFFFFFFF)
val LightText = Color(0xFF1F1D1B)
val LightSecondary = Color(0xFF7A746C)
val LightSeparator = Color(0xFFEAE2D6)
val LightRaised = Color(0xFFF2ECE3)
val LightAccentSoft = Color(0xFFF5E6DC)
val LightAccent = MoteAccent
val MoteWarning = Color(0xFFC47A2C)
val MoteSuccess = Color(0xFF4E8B68)

@Immutable
data class MotePalette(
    val dark: Boolean,
    val background: Color,
    val card: Color,
    val text: Color,
    val secondary: Color,
    val separator: Color,
    val raised: Color,
    val accentSoft: Color,
    val accent: Color,
    val accentDeep: Color,
    val onAccent: Color,
    val warning: Color,
    val success: Color,
    val field: Color,
    val imagePlaceholder: Color,
)

val LightPalette = MotePalette(
    dark = false,
    background = Color(0xFFFAF6F0),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF1F1D1B),
    secondary = Color(0xFF7A746C),
    separator = Color(0xFFEAE2D6),
    raised = Color(0xFFF2ECE3),
    accentSoft = Color(0xFFF5E6DC),
    accent = MoteAccent,
    accentDeep = Color(0xFF7C2615),
    onAccent = Color(0xFFFFF8F3),
    warning = MoteWarning,
    success = MoteSuccess,
    field = Color(0xFFFBF8F3),
    imagePlaceholder = Color(0xFFEFE7DB),
)

val DarkPalette = MotePalette(
    dark = true,
    background = Color(0xFF141311),
    card = Color(0xFF201E1B),
    text = Color(0xFFF2ECE2),
    secondary = Color(0xFFA59D92),
    separator = Color(0xFF353029),
    raised = Color(0xFF2B2823),
    accentSoft = Color(0xFF3B241C),
    accent = Color(0xFFF0A47D),
    accentDeep = Color(0xFFF6BE9F),
    onAccent = Color(0xFF2B1007),
    warning = Color(0xFFD99B57),
    success = Color(0xFF81BB97),
    field = Color(0xFF26231F),
    imagePlaceholder = Color(0xFF2E2A25),
)

val LocalMotePalette = staticCompositionLocalOf { LightPalette }

enum class ThemeMode(val key: String) {
    System("system"),
    Light("light"),
    Dark("dark");

    companion object {
        fun fromKey(value: String?): ThemeMode = entries.firstOrNull { it.key == value } ?: System
    }
}

private val LightColors = lightColorScheme(
    primary = LightPalette.accent,
    onPrimary = LightPalette.onAccent,
    primaryContainer = LightPalette.accentSoft,
    onPrimaryContainer = Color(0xFF3A0D04),
    background = LightPalette.background,
    onBackground = LightPalette.text,
    surface = LightPalette.card,
    onSurface = LightPalette.text,
    surfaceVariant = LightPalette.raised,
    onSurfaceVariant = LightPalette.secondary,
    outline = LightPalette.separator,
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = DarkPalette.accent,
    onPrimary = DarkPalette.onAccent,
    primaryContainer = DarkPalette.accentSoft,
    onPrimaryContainer = Color(0xFFFFDBCB),
    background = DarkPalette.background,
    onBackground = DarkPalette.text,
    surface = DarkPalette.card,
    onSurface = DarkPalette.text,
    surfaceVariant = DarkPalette.raised,
    onSurfaceVariant = DarkPalette.secondary,
    outline = DarkPalette.separator,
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
        fontFamily = MoteDisplay,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 39.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = MoteDisplay,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 33.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = MoteDisplay,
        fontWeight = FontWeight.Normal,
        fontSize = 23.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = MoteDisplay,
        fontWeight = FontWeight.Normal,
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
fun MoteTheme(
    mode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val palette = if (dark) DarkPalette else LightPalette
    androidx.compose.runtime.CompositionLocalProvider(LocalMotePalette provides palette) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = MoteTypography,
            shapes = MoteShapes,
            content = content,
        )
    }
}
