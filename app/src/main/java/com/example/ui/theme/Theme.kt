package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val cardFillTop: Color,
    val cardFillBottom: Color,
    val pillFill: Color,
    val chipFill: Color,
    val borderHighlight: Color,
    val borderSoft: Color,
    val borderDarkRim: Color,
    val innerGlow: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val warning: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val shadowColor: Color,
    val navBarFill: Color,
    val navPillActive: Color,
)

private val LightGlassPalette = GlassPalette(
    isDark = false,
    cardFillTop = Color(0xCCFFFFFF),
    cardFillBottom = Color(0x99F4F6F1),
    pillFill = Color(0xC7FFFFFF),
    chipFill = Color(0x7AFFFFFF),
    borderHighlight = Color(0xF5FFFFFF),
    borderSoft = Color(0x66FFFFFF),
    borderDarkRim = Color(0x1F2D5E3F),
    innerGlow = Color(0x52FFFFFF),
    accent = SagePrimary,
    accentSoft = Color(0x262D5E3F),
    onAccent = Color.White,
    warning = AmberAccent,
    danger = CoralAlert,
    textPrimary = CharcoalText,
    textSecondary = MutedSageText,
    shadowColor = Color(0x1E182B1E),
    navBarFill = Color(0xCCF7F8F4),
    navPillActive = Color(0xFFE0ECE3),
)

private val DarkGlassPalette = GlassPalette(
    isDark = true,
    cardFillTop = Color(0xA6192E28),
    cardFillBottom = Color(0x800F1E1A),
    pillFill = Color(0xB8182C26),
    chipFill = Color(0x52FFFFFF),
    borderHighlight = Color(0x6BA4F2D1),
    borderSoft = Color(0x26FFFFFF),
    borderDarkRim = Color(0x66000000),
    innerGlow = Color(0x1A7AEAB8),
    accent = EmeraldGlow,
    accentSoft = Color(0x295FE0A8),
    onAccent = Color(0xFF072118),
    warning = Color(0xFFF3B462),
    danger = Color(0xFFFF7A7A),
    textPrimary = MistText,
    textSecondary = MistMutedText,
    shadowColor = Color(0x59000000),
    navBarFill = Color(0xBA142520),
    navPillActive = Color(0x365FE0A8),
)

val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }

private val LightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = SagePrimaryLight,
    onSecondary = Color.White,
    background = IvoryBackground,
    onBackground = CharcoalText,
    surface = IvorySurface,
    onSurface = CharcoalText,
    surfaceVariant = Color(0xFFE7EBE4),
    onSurfaceVariant = MutedSageText,
    error = CoralAlert,
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = Color(0xFF072118),
    primaryContainer = EmeraldGlowSoft,
    onPrimaryContainer = MistText,
    secondary = Color(0xFF9EEFD0),
    onSecondary = Color(0xFF0A2118),
    background = MidnightBg,
    onBackground = MistText,
    surface = MidnightSurface,
    onSurface = MistText,
    surfaceVariant = Color(0xFF19302A),
    onSurfaceVariant = MistMutedText,
    error = Color(0xFFFF7A7A),
)

val PordaShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun PordaShieldTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PordaTypography,
            shapes = PordaShapes,
            content = content,
        )
    }
}
