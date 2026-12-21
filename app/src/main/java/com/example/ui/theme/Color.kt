package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// FLUID OS — iOS-STYLE LIGHT & DARK FROSTED GLASS PALETTE
// Claro = Luminous iOS pearl/sage glass · Oscuro = Deep iOS obsidian glass
// Adaptativo = Automatically follows Android system dark/light theme
// ============================================================================

val PetrolDeep = Color(0xFF04292E)
val PetrolMid = Color(0xFF144247)
val PetrolSoft = Color(0xFF2D5558)
val WarmRingOrange = Color(0xFFE67822)
val WarmRingAmber = Color(0xFFFF9F43)

fun colorSchemeForPalette(
    @Suppress("UNUSED_PARAMETER") style: FluidThemeStyle,
    isDark: Boolean
): ColorScheme = if (isDark) IosGlassDarkScheme else IosGlassLightScheme

val IosGlassLightScheme = lightColorScheme(
    primary = PetrolDeep,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEAE8),
    onPrimaryContainer = Color(0xFF042327),
    secondary = Color(0xFF3E6165),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2ECEA),
    onSecondaryContainer = Color(0xFF102A2D),
    tertiary = WarmRingOrange,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE7D2),
    onTertiaryContainer = Color(0xFF4C1F00),
    background = Color(0xFFEEF3F2),
    onBackground = Color(0xFF0B1F22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1F22),
    surfaceVariant = Color(0xFFE2EAE9),
    onSurfaceVariant = Color(0xFF4A6063),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F9F9),
    surfaceContainer = Color(0xFFEDF2F1),
    surfaceContainerHigh = Color(0xFFE4ECEB),
    surfaceContainerHighest = Color(0xFFD8E3E1),
    outline = Color(0xFF6B8184),
    outlineVariant = Color(0xFFCFDADA),
    error = Color(0xFFD13242),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDFE2),
    onErrorContainer = Color(0xFF4A060E)
)

val IosGlassDarkScheme = darkColorScheme(
    primary = Color(0xFF8CD0CC),
    onPrimary = Color(0xFF051C1F),
    primaryContainer = Color(0xFF173135),
    onPrimaryContainer = Color(0xFFE8F5F4),
    secondary = Color(0xFFACC2C5),
    onSecondary = Color(0xFF0D1D20),
    secondaryContainer = Color(0xFF1A282B),
    onSecondaryContainer = Color(0xFFDAE6E8),
    tertiary = WarmRingAmber,
    onTertiary = Color(0xFF3F1A00),
    tertiaryContainer = Color(0xFF4F2B0D),
    onTertiaryContainer = Color(0xFFFFE3C8),
    background = Color(0xFF070B0D),
    onBackground = Color(0xFFF3F7F7),
    surface = Color(0xFF12191C),
    onSurface = Color(0xFFF3F7F7),
    surfaceVariant = Color(0xFF1C262A),
    onSurfaceVariant = Color(0xFF9FB2B5),
    surfaceContainerLowest = Color(0xFF040708),
    surfaceContainerLow = Color(0xFF0E1417),
    surfaceContainer = Color(0xFF141C20),
    surfaceContainerHigh = Color(0xFF1B252A),
    surfaceContainerHighest = Color(0xFF243036),
    outline = Color(0xFF4B5F63),
    outlineVariant = Color(0xFF253237),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF46000A),
    errorContainer = Color(0xFF5D141F),
    onErrorContainer = Color(0xFFFFDCE0)
)

// Distinct Project Category Swatches (balanced for both iOS Light & Dark)
val ProjectAccentColors = listOf(
    Color(0xFF0E8A94), // Mineral Teal
    Color(0xFFE67822), // Warm Tangerine
    Color(0xFF5E6AD2), // Soft Indigo
    Color(0xFF10B981), // Sage Emerald
    Color(0xFFD97706), // Amber Gold
    Color(0xFFD9537B), // Rose Quartz
    Color(0xFF2563EB), // Deep Sky
    Color(0xFF65A30D)  // Olive Lime
)
