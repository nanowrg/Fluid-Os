package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// FLUID OS — Neutral iOS-inspired fallback schemes for Android < 12.
// On Android 12+ ALL 3 modes (Claro, Oscuro, Dinámico) use Material You
// dynamic colors derived automatically from the user's wallpaper.
// ============================================================================

val IosSystemBlueLight = Color(0xFF007AFF)
val IosSystemBlueDark = Color(0xFF0A84FF)
val WarmRingOrange = Color(0xFFFF9500)
val WarmRingAmber = Color(0xFFFF9F0A)

data class PaletteBackdropColors(
    val base: Color,
    val topRight: Color,
    val bottomLeft: Color,
    val deepCorner: Color,
    val accentSolid: Color,
    val onAccentSolid: Color,
    val ringAccent: Color
)

internal val NeutralIosLightScheme = lightColorScheme(
    primary = IosSystemBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0EEFF),
    onPrimaryContainer = Color(0xFF002A5C),
    secondary = Color(0xFF5856D6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E9F8),
    onSecondaryContainer = Color(0xFF1F1D5B),
    tertiary = WarmRingOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEDD5),
    onTertiaryContainer = Color(0xFF4A2500),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF111114),
    surface = Color.White,
    onSurface = Color(0xFF111114),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF63636B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9F9FB),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFEAEAEE),
    surfaceContainerHighest = Color(0xFFDFDFE5),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFFD1D1D6),
    error = Color(0xFFFF3B30),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E3),
    onErrorContainer = Color(0xFF540000)
)

internal val NeutralIosDarkScheme = darkColorScheme(
    primary = IosSystemBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF112A48),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = Color(0xFF5E5CE6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E1E3A),
    onSecondaryContainer = Color(0xFFE3E2FF),
    tertiary = WarmRingAmber,
    onTertiary = Color(0xFF3A1E00),
    tertiaryContainer = Color(0xFF4A2A00),
    onTertiaryContainer = Color(0xFFFFE6C2),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF0D0D10),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF09090C),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF1A1A1F),
    surfaceContainerHighest = Color(0xFF24242B),
    outline = Color(0xFF48484E),
    outlineVariant = Color(0xFF242429),
    error = Color(0xFFFF453A),
    onError = Color.White,
    errorContainer = Color(0xFF4A0E0B),
    onErrorContainer = Color(0xFFFFDAD6)
)

// Distinct Project Category Swatches (semantic accents for project emblems & cards)
val ProjectAccentColors = listOf(
    Color(0xFF0A84FF),
    Color(0xFFFF9F0A),
    Color(0xFF5E5CE6),
    Color(0xFF30D158),
    Color(0xFF64D2FF),
    Color(0xFFFF375F),
    Color(0xFFBF5AF2),
    Color(0xFFAC8E68)
)
