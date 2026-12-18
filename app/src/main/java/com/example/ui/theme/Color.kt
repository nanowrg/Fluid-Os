package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// 1. BRUTALIST PALETTE (Monochrome + Razor-sharp Signal Accent)
// ============================================================================
val BrutalistLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0D0D0D),
    onPrimary = Color(0xFFF7F7F2),
    primaryContainer = Color(0xFFFF3B00),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF262626),
    onSecondary = Color(0xFFF7F7F2),
    secondaryContainer = Color(0xFFE6E6DF),
    onSecondaryContainer = Color(0xFF0D0D0D),
    tertiary = Color(0xFFFF3B00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE4DC),
    onTertiaryContainer = Color(0xFF7A1C00),
    background = Color(0xFFF5F5EF),
    onBackground = Color(0xFF0D0D0D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D0D0D),
    surfaceVariant = Color(0xFFE9E9E2),
    onSurfaceVariant = Color(0xFF3A3A36),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F8F4),
    surfaceContainer = Color(0xFFEFEFE8),
    surfaceContainerHigh = Color(0xFFE5E5DD),
    surfaceContainerHighest = Color(0xFFDCDCD3),
    outline = Color(0xFF0D0D0D),
    outlineVariant = Color(0xFF52524C),
    error = Color(0xFFD90429),
    onError = Color(0xFFFFFFFF)
)

val BrutalistDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5EF),
    onPrimary = Color(0xFF080808),
    primaryContainer = Color(0xFFD9FF00),
    onPrimaryContainer = Color(0xFF080808),
    secondary = Color(0xFFD4D4CD),
    onSecondary = Color(0xFF080808),
    secondaryContainer = Color(0xFF1F1F1D),
    onSecondaryContainer = Color(0xFFF5F5EF),
    tertiary = Color(0xFFFF4D1A),
    onTertiary = Color(0xFF080808),
    tertiaryContainer = Color(0xFF3B1205),
    onTertiaryContainer = Color(0xFFFFB49E),
    background = Color(0xFF080808),
    onBackground = Color(0xFFF5F5EF),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFF5F5EF),
    surfaceVariant = Color(0xFF1E1E1C),
    onSurfaceVariant = Color(0xFFB8B8B0),
    surfaceContainerLowest = Color(0xFF080808),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF1A1A18),
    surfaceContainerHigh = Color(0xFF232320),
    surfaceContainerHighest = Color(0xFF2D2D2A),
    outline = Color(0xFFF5F5EF),
    outlineVariant = Color(0xFF6B6B64),
    error = Color(0xFFFF3B5C),
    onError = Color(0xFF080808)
)

// ============================================================================
// 2. MINIMALIST EXPRESSIVE PALETTE (San Francisco / M3 Clean Fluidity)
// ============================================================================
val MinimalistLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = Color(0xFF312E81),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEDF0F5),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFD5DEE9),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

val MinimalistDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF062030),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFF818CF8),
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF312E81),
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF0B0F1A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121826),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1B2436),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF080C14),
    surfaceContainerLow = Color(0xFF111725),
    surfaceContainer = Color(0xFF172033),
    surfaceContainerHigh = Color(0xFF1F2A40),
    surfaceContainerHighest = Color(0xFF27344E),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

// ============================================================================
// 3. CYBERPUNK PALETTE (Neon Cyan, Magenta & Acid Volt)
// ============================================================================
val CyberpunkLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0057FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E6FF),
    onPrimaryContainer = Color(0xFF001C5C),
    secondary = Color(0xFFD9006C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9EA),
    onSecondaryContainer = Color(0xFF520026),
    tertiary = Color(0xFF00A896),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCBFBF4),
    onTertiaryContainer = Color(0xFF003B34),
    background = Color(0xFFECF2FF),
    onBackground = Color(0xFF090D24),
    surface = Color(0xFFF7FAFF),
    onSurface = Color(0xFF090D24),
    surfaceVariant = Color(0xFFDCE6FA),
    onSurfaceVariant = Color(0xFF2E3861),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F6FF),
    surfaceContainer = Color(0xFFE5ECFC),
    surfaceContainerHigh = Color(0xFFD7E1F7),
    surfaceContainerHighest = Color(0xFFC8D6F3),
    outline = Color(0xFF0057FF),
    outlineVariant = Color(0xFF93A8E0),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

val CyberpunkDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF00F0FF),
    onPrimary = Color(0xFF04141F),
    primaryContainer = Color(0xFF003B4D),
    onPrimaryContainer = Color(0xFFB8FAFF),
    secondary = Color(0xFFFF2A85),
    onSecondary = Color(0xFF240010),
    secondaryContainer = Color(0xFF59002B),
    onSecondaryContainer = Color(0xFFFFB8D6),
    tertiary = Color(0xFFFCEE09),
    onTertiary = Color(0xFF1A1800),
    tertiaryContainer = Color(0xFF3E3A00),
    onTertiaryContainer = Color(0xFFFFF899),
    background = Color(0xFF060711),
    onBackground = Color(0xFFE6F4FF),
    surface = Color(0xFF0C1022),
    onSurface = Color(0xFFE6F4FF),
    surfaceVariant = Color(0xFF151C38),
    onSurfaceVariant = Color(0xFF8FA7D9),
    surfaceContainerLowest = Color(0xFF05060E),
    surfaceContainerLow = Color(0xFF0B0E1D),
    surfaceContainer = Color(0xFF11162B),
    surfaceContainerHigh = Color(0xFF171E38),
    surfaceContainerHighest = Color(0xFF1E2747),
    outline = Color(0xFF00F0FF),
    outlineVariant = Color(0xFF2D3B6E),
    error = Color(0xFFFF3366),
    onError = Color(0xFF20000A)
)

// Distinct Project Category Swatches (8 curated hues)
val ProjectAccentColors = listOf(
    Color(0xFF00B4D8), // Cyan
    Color(0xFFFF3B00), // Vermilion
    Color(0xFF7C3AED), // Violet
    Color(0xFF10B981), // Emerald
    Color(0xFFF59E0B), // Amber
    Color(0xFFEC4899), // Magenta
    Color(0xFF2563EB), // Cobalt
    Color(0xFF84CC16)  // Lime
)
