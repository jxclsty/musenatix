package com.musenatix.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val BgPrimary = Color(0xFF101116)
private val BgSecondary = Color(0xFF1B1C24)
private val CardBg = Color(0xFF242530)
private val Accent = Color(0xFF8B5CF6)
private val AccentSoft = Color(0xFFA78BFA)
private val TextSecondary = Color(0xFFA1A1AA)
private val ErrorRed = Color(0xFFF87171)

/** Success green from the design system, used for status dots. */
val SuccessColor = Color(0xFF4ADE80)

private val DarkScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF332A57),
    onPrimaryContainer = Color.White,
    secondary = AccentSoft,
    onSecondary = BgPrimary,
    secondaryContainer = Color(0xFF332A57),
    onSecondaryContainer = Color.White,
    background = BgPrimary,
    onBackground = Color.White,
    surface = BgSecondary,
    onSurface = Color.White,
    surfaceVariant = CardBg,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = BgSecondary,
    surfaceContainerHigh = CardBg,
    surfaceContainerHighest = CardBg,
    error = ErrorRed,
    onError = BgPrimary,
    outline = Color(0xFF3A3B48),
    outlineVariant = Color(0xFF2E2F3A),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5DEFF),
    onPrimaryContainer = Color(0xFF2A1B5C),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5DEFF),
    onSecondaryContainer = Color(0xFF2A1B5C),
    background = Color(0xFFF6F6FA),
    onBackground = BgPrimary,
    surface = Color.White,
    onSurface = BgPrimary,
    surfaceVariant = Color(0xFFEDEBF5),
    onSurfaceVariant = Color(0xFF5B5B66),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF1EFF8),
    surfaceContainerHighest = Color(0xFFEDEBF5),
    error = Color(0xFFDC2626),
    onError = Color.White,
    outline = Color(0xFFC9C7D6),
    outlineVariant = Color(0xFFE0DEEA),
)

private val BaseTypography = Typography()
private val AppTypography = BaseTypography.copy(
    headlineMedium = BaseTypography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = BaseTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = BaseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MusenatixTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
