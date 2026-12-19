package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// MATERIAL 3 EXPRESSIVE FALLBACK PALETTES (used on Android < 12)
// On Android 12+, system Dynamic Colors override these automatically.
// ============================================================================
val ExpressiveLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2855CC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF0A2468),
    secondary = Color(0xFF0E7470),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCAF5F1),
    onSecondaryContainer = Color(0xFF073B39),
    tertiary = Color(0xFF6D4AFF),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE9E2FF),
    onTertiaryContainer = Color(0xFF240F6B),
    background = Color(0xFFF6F7FC),
    onBackground = Color(0xFF121622),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121622),
    surfaceVariant = Color(0xFFEAEFF8),
    onSurfaceVariant = Color(0xFF475066),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F6FB),
    surfaceContainer = Color(0xFFEDF1F9),
    surfaceContainerHigh = Color(0xFFE3E9F4),
    surfaceContainerHighest = Color(0xFFD8E0EE),
    outline = Color(0xFF758099),
    outlineVariant = Color(0xFFD3DBE8),
    error = Color(0xFFCF2440),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDADE),
    onErrorContainer = Color(0xFF4A0614)
)

val ExpressiveDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFAFC4FF),
    onPrimary = Color(0xFF0D286B),
    primaryContainer = Color(0xFF1B3B91),
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = Color(0xFF7BDCD4),
    onSecondary = Color(0xFF033734),
    secondaryContainer = Color(0xFF09514E),
    onSecondaryContainer = Color(0xFFCAF5F1),
    tertiary = Color(0xFFCBBFFF),
    onTertiary = Color(0xFF2F177D),
    tertiaryContainer = Color(0xFF472CA8),
    onTertiaryContainer = Color(0xFFE9E2FF),
    background = Color(0xFF0E121B),
    onBackground = Color(0xFFECEFF7),
    surface = Color(0xFF141A26),
    onSurface = Color(0xFFECEFF7),
    surfaceVariant = Color(0xFF202838),
    onSurfaceVariant = Color(0xFF9EA9C0),
    surfaceContainerLowest = Color(0xFF0A0D14),
    surfaceContainerLow = Color(0xFF121722),
    surfaceContainer = Color(0xFF182030),
    surfaceContainerHigh = Color(0xFF20293C),
    surfaceContainerHighest = Color(0xFF2A344B),
    outline = Color(0xFF56627D),
    outlineVariant = Color(0xFF2A3347),
    error = Color(0xFFFF889A),
    onError = Color(0xFF530016),
    errorContainer = Color(0xFF780E27),
    onErrorContainer = Color(0xFFFFDADE)
)

/**
 * Converts any dark Material 3 ColorScheme (including Android 12+ dynamicDarkColorScheme)
 * into a true OLED #000000 black surface hierarchy while keeping vibrant accent hues intact.
 */
fun ColorScheme.toAmoledPureBlack(): ColorScheme = copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080808),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF222222),
    surfaceVariant = Color(0xFF141414),
    outlineVariant = Color(0xFF2A2A2A)
)

// Distinct Project Category Swatches (8 curated expressive hues)
val ProjectAccentColors = listOf(
    Color(0xFF0EA5E9), // Sky Cyan
    Color(0xFFEF4444), // Coral Red
    Color(0xFF8B5CF6), // Iris Violet
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Warm Amber
    Color(0xFFEC4899), // Rose Pink
    Color(0xFF3B82F6), // Cobalt Blue
    Color(0xFF84CC16)  // Fresh Lime
)
