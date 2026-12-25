package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// FLUID OS — Official Apple HIG iOS semantic colors & fallback schemes.
// On Android 12+ ALL 3 modes (Claro, Oscuro, Dinámico) blend Material You
// dynamic wallpaper accents with authentic iOS surface/label/separator tiers.
// ============================================================================

// Official iOS System Tint Colors (Light / Dark)
val IosSystemBlueLight = Color(0xFF007AFF)
val IosSystemBlueDark = Color(0xFF0A84FF)
val IosSystemGreenLight = Color(0xFF34C759)
val IosSystemGreenDark = Color(0xFF30D158)
val IosSystemIndigoLight = Color(0xFF5856D6)
val IosSystemIndigoDark = Color(0xFF5E5CE6)
val IosSystemRedLight = Color(0xFFFF3B30)
val IosSystemRedDark = Color(0xFFFF453A)
val IosSystemTealLight = Color(0xFF30B0C7)
val IosSystemTealDark = Color(0xFF40C8E0)
val WarmRingOrange = Color(0xFFFF9500)
val WarmRingAmber = Color(0xFFFF9F0A)

// Official iOS Semantic Label, Separator & Fill Tokens
val IosLabelPrimaryLight = Color(0xFF000000)
val IosLabelSecondaryLight = Color(0x993C3C43) // 60%
val IosLabelTertiaryLight = Color(0x4D3C3C43)  // 30%
val IosSeparatorLight = Color(0x4A3C3C43)      // 29%
val IosOpaqueSeparatorLight = Color(0xFFC6C6C8)
val IosFillPrimaryLight = Color(0x33787880)    // 20%
val IosFillSecondaryLight = Color(0x29787880)  // 16%
val IosFillTertiaryLight = Color(0x1F767680)   // 12%
val IosFillQuaternaryLight = Color(0x14747480) // 8%

val IosLabelPrimaryDark = Color(0xFFFFFFFF)
val IosLabelSecondaryDark = Color(0x99EBEBF5)  // 60%
val IosLabelTertiaryDark = Color(0x4DEBEBF5)   // 30%
val IosSeparatorDark = Color(0x99545458)       // 60%
val IosOpaqueSeparatorDark = Color(0xFF38383A)
val IosFillPrimaryDark = Color(0x5C787880)     // 36%
val IosFillSecondaryDark = Color(0x52787880)   // 32%
val IosFillTertiaryDark = Color(0x3D767680)    // 24%
val IosFillQuaternaryDark = Color(0x2E767680)  // 18%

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
    secondary = IosSystemIndigoLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E9F8),
    onSecondaryContainer = Color(0xFF1F1D5B),
    tertiary = WarmRingOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEDD5),
    onTertiaryContainer = Color(0xFF4A2500),
    background = Color(0xFFF2F2F7),            // systemGroupedBackground
    onBackground = IosLabelPrimaryLight,
    surface = Color(0xFFFFFFFF),               // secondarySystemGroupedBackground
    onSurface = IosLabelPrimaryLight,
    surfaceVariant = Color(0xFFE5E5EA),        // systemGray5
    onSurfaceVariant = Color(0xFF636366),      // accessible secondaryLabel equivalent
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7FA),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFE5E5EA),
    surfaceContainerHighest = Color(0xFFD1D1D6),
    outline = Color(0xFF8E8E93),               // systemGray
    outlineVariant = IosOpaqueSeparatorLight,
    error = IosSystemRedLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E3),
    onErrorContainer = Color(0xFF540000)
)

internal val NeutralIosDarkScheme = darkColorScheme(
    primary = IosSystemBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF112A48),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = IosSystemIndigoDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E1E3A),
    onSecondaryContainer = Color(0xFFE3E2FF),
    tertiary = WarmRingAmber,
    onTertiary = Color(0xFF3A1E00),
    tertiaryContainer = Color(0xFF4A2A00),
    onTertiaryContainer = Color(0xFFFFE6C2),
    background = Color(0xFF000000),            // Pure OLED systemBackground
    onBackground = IosLabelPrimaryDark,
    surface = Color(0xFF1C1C1E),               // secondarySystemBackground (elevated)
    onSurface = IosLabelPrimaryDark,
    surfaceVariant = Color(0xFF2C2C2E),        // tertiarySystemBackground
    onSurfaceVariant = Color(0xFFA1A1A6),      // crisp legible secondaryLabel on OLED
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF121214),
    surfaceContainer = Color(0xFF1C1C1E),      // HIG secondarySystemBackground
    surfaceContainerHigh = Color(0xFF2C2C2E),  // HIG tertiarySystemBackground
    surfaceContainerHighest = Color(0xFF3A3A3C), // HIG systemGray4 elevated
    outline = Color(0xFF636366),               // systemGray2 dark
    outlineVariant = IosOpaqueSeparatorDark,
    error = IosSystemRedDark,
    onError = Color.White,
    errorContainer = Color(0xFF4A0E0B),
    onErrorContainer = Color(0xFFFFDAD6)
)

// Official iOS System Swatches for Project emblems & cards
val ProjectAccentColors = listOf(
    Color(0xFF0A84FF), // systemBlue
    Color(0xFFFF9F0A), // systemOrange
    Color(0xFF5E5CE6), // systemIndigo
    Color(0xFF30D158), // systemGreen
    Color(0xFF64D2FF), // systemCyan
    Color(0xFFFF375F), // systemPink
    Color(0xFFBF5AF2), // systemPurple
    Color(0xFFAC8E68)  // systemBrown
)
