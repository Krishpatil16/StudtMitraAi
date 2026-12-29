package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class CampusExtraColors(
    val sidebar: Color,
    val cardBorder: Color,
    val tableHeaderBg: Color,
    val tableRowAltBg: Color,
    val capCardBg: Color,
    val isDark: Boolean,
)

private val LightExtraColors = CampusExtraColors(
    sidebar = LightSidebar,
    cardBorder = LightBorder,
    tableHeaderBg = LightTableHeaderBg,
    tableRowAltBg = LightTableRowAltBg,
    capCardBg = SidebarCapCardBgLight,
    isDark = false,
)

private val DarkExtraColors = CampusExtraColors(
    sidebar = DarkSidebar,
    cardBorder = DarkBorder,
    tableHeaderBg = DarkTableHeaderBg,
    tableRowAltBg = DarkTableRowAltBg,
    capCardBg = SidebarCapCardBgDark,
    isDark = true,
)

val LocalCampusColors = staticCompositionLocalOf { LightExtraColors }

private val CampusLightColorScheme = lightColorScheme(
    primary = CampusPurple,
    onPrimary = Color.White,
    primaryContainer = BadgeLavenderBg,
    onPrimaryContainer = CampusIndigo,
    secondary = BadgeBlueFg,
    onSecondary = Color.White,
    secondaryContainer = BadgeBlueBg,
    onSecondaryContainer = Color(0xFF1D4ED8),
    tertiary = BadgeMintFg,
    onTertiary = Color.White,
    tertiaryContainer = BadgeMintBg,
    onTertiaryContainer = Color(0xFF15803D),
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceMuted,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFEFEBFB),
    error = SemanticError,
    onError = Color.White,
)

private val CampusDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF282154),
    onPrimaryContainer = Color(0xFFDCD3FF),
    secondary = DarkSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF162A52),
    onSecondaryContainer = Color(0xFFBBD7FF),
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF042F3B),
    tertiaryContainer = Color(0xFF123640),
    onTertiaryContainer = Color(0xFFA5F3FC),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceMuted,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1E2844),
    error = SemanticErrorDark,
    onError = Color(0xFF3E0A0A),
)

private val CampusShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CampusMindTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CampusDarkColorScheme else CampusLightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    CompositionLocalProvider(LocalCampusColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CampusTypography,
            shapes = CampusShapes,
            content = content,
        )
    }
}
