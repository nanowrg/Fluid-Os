package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ============================================================================
// FLUID OS — 4 iOS-STYLE FROSTED GLASS PALETTES (Each with Claro & Oscuro)
// 1. Salvia (PETROL)     2. Zafiro (OCEAN)
// 3. Lavanda (LAVENDER)  4. Terracota (TERRACOTTA)
// ============================================================================

val PetrolDeep = Color(0xFF04292E)
val WarmRingOrange = Color(0xFFE67822)
val WarmRingAmber = Color(0xFFFF9F43)

data class PaletteBackdropColors(
    val base: Color,
    val topRight: Color,
    val bottomLeft: Color,
    val deepCorner: Color,
    val accentSolid: Color,
    val onAccentSolid: Color,
    val ringAccent: Color
)

fun paletteBackdropColors(style: FluidThemeStyle, isDark: Boolean): PaletteBackdropColors = when (style) {
    FluidThemeStyle.PETROL -> if (isDark) {
        PaletteBackdropColors(
            base = Color(0xFF070B0D),
            topRight = Color(0xFF142428),
            bottomLeft = Color(0xFF0D1B1F),
            deepCorner = Color(0xFF030506),
            accentSolid = Color(0xFF8CD0CC),
            onAccentSolid = Color(0xFF061B1E),
            ringAccent = WarmRingAmber
        )
    } else {
        PaletteBackdropColors(
            base = Color(0xFFEEF3F2),
            topRight = Color(0xFFFFFFFF),
            bottomLeft = Color(0xFFE0EAE8),
            deepCorner = Color(0xFFD3E1DF),
            accentSolid = Color(0xFF04292E),
            onAccentSolid = Color.White,
            ringAccent = WarmRingOrange
        )
    }

    FluidThemeStyle.OCEAN -> if (isDark) {
        PaletteBackdropColors(
            base = Color(0xFF070A10),
            topRight = Color(0xFF121F34),
            bottomLeft = Color(0xFF0C1524),
            deepCorner = Color(0xFF04060B),
            accentSolid = Color(0xFF8EB8FF),
            onAccentSolid = Color(0xFF0A1D42),
            ringAccent = Color(0xFFFF8F6B)
        )
    } else {
        PaletteBackdropColors(
            base = Color(0xFFEEF2F8),
            topRight = Color(0xFFFFFFFF),
            bottomLeft = Color(0xFFDDE6F5),
            deepCorner = Color(0xFFCFDCF0),
            accentSolid = Color(0xFF1D4ED8),
            onAccentSolid = Color.White,
            ringAccent = Color(0xFFE86B43)
        )
    }

    FluidThemeStyle.LAVENDER -> if (isDark) {
        PaletteBackdropColors(
            base = Color(0xFF09070F),
            topRight = Color(0xFF1F1633),
            bottomLeft = Color(0xFF140F22),
            deepCorner = Color(0xFF05040A),
            accentSolid = Color(0xFFC5B1FF),
            onAccentSolid = Color(0xFF21114D),
            ringAccent = Color(0xFFF5B851)
        )
    } else {
        PaletteBackdropColors(
            base = Color(0xFFF3F0F9),
            topRight = Color(0xFFFFFFFF),
            bottomLeft = Color(0xFFE7E0F6),
            deepCorner = Color(0xFFDBD2F0),
            accentSolid = Color(0xFF5B3FC4),
            onAccentSolid = Color.White,
            ringAccent = Color(0xFFD98C26)
        )
    }

    FluidThemeStyle.TERRACOTTA -> if (isDark) {
        PaletteBackdropColors(
            base = Color(0xFF0F0807),
            topRight = Color(0xFF2B1814),
            bottomLeft = Color(0xFF1C100D),
            deepCorner = Color(0xFF090404),
            accentSolid = Color(0xFFFFB099),
            onAccentSolid = Color(0xFF3E140B),
            ringAccent = Color(0xFF6DD3C3)
        )
    } else {
        PaletteBackdropColors(
            base = Color(0xFFF8F1EE),
            topRight = Color(0xFFFFFFFF),
            bottomLeft = Color(0xFFF1E2DC),
            deepCorner = Color(0xFFE8D3CA),
            accentSolid = Color(0xFFB54835),
            onAccentSolid = Color.White,
            ringAccent = Color(0xFF1E8A7A)
        )
    }
}

fun colorSchemeForPalette(style: FluidThemeStyle, isDark: Boolean): ColorScheme = when (style) {
    FluidThemeStyle.PETROL -> if (isDark) PetrolDarkScheme else PetrolLightScheme
    FluidThemeStyle.OCEAN -> if (isDark) OceanDarkScheme else OceanLightScheme
    FluidThemeStyle.LAVENDER -> if (isDark) LavenderDarkScheme else LavenderLightScheme
    FluidThemeStyle.TERRACOTTA -> if (isDark) TerracottaDarkScheme else TerracottaLightScheme
}

// 1. Salvia (Petrol Teal)
private val PetrolLightScheme = lightColorScheme(
    primary = Color(0xFF04292E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEAE8),
    onPrimaryContainer = Color(0xFF042327),
    secondary = Color(0xFF3E6165),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2ECEA),
    onSecondaryContainer = Color(0xFF102A2D),
    tertiary = WarmRingOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7D2),
    onTertiaryContainer = Color(0xFF4C1F00),
    background = Color(0xFFEEF3F2),
    onBackground = Color(0xFF0B1F22),
    surface = Color.White,
    onSurface = Color(0xFF0B1F22),
    surfaceVariant = Color(0xFFE2EAE9),
    onSurfaceVariant = Color(0xFF4A6063),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F9F9),
    surfaceContainer = Color(0xFFEDF2F1),
    surfaceContainerHigh = Color(0xFFE4ECEB),
    surfaceContainerHighest = Color(0xFFD8E3E1),
    outline = Color(0xFF6B8184),
    outlineVariant = Color(0xFFCFDADA),
    error = Color(0xFFD13242),
    onError = Color.White,
    errorContainer = Color(0xFFFFDFE2),
    onErrorContainer = Color(0xFF4A060E)
)

private val PetrolDarkScheme = darkColorScheme(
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

// 2. Zafiro (Sapphire Blue)
private val OceanLightScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBE7FF),
    onPrimaryContainer = Color(0xFF0A225F),
    secondary = Color(0xFF3E567F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1E8F5),
    onSecondaryContainer = Color(0xFF11203B),
    tertiary = Color(0xFFE86B43),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE4DB),
    onTertiaryContainer = Color(0xFF4F1808),
    background = Color(0xFFEEF2F8),
    onBackground = Color(0xFF0E1726),
    surface = Color.White,
    onSurface = Color(0xFF0E1726),
    surfaceVariant = Color(0xFFE2E8F2),
    onSurfaceVariant = Color(0xFF4B5870),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F8FC),
    surfaceContainer = Color(0xFFEDF1F8),
    surfaceContainerHigh = Color(0xFFE3EAF4),
    surfaceContainerHighest = Color(0xFFD7E0EE),
    outline = Color(0xFF6D7C96),
    outlineVariant = Color(0xFFCFD8E8),
    error = Color(0xFFD13242),
    onError = Color.White,
    errorContainer = Color(0xFFFFDFE2),
    onErrorContainer = Color(0xFF4A060E)
)

private val OceanDarkScheme = darkColorScheme(
    primary = Color(0xFF8EB8FF),
    onPrimary = Color(0xFF0A204C),
    primaryContainer = Color(0xFF193059),
    onPrimaryContainer = Color(0xFFE0EBFF),
    secondary = Color(0xFFAABBD6),
    onSecondary = Color(0xFF111D30),
    secondaryContainer = Color(0xFF192436),
    onSecondaryContainer = Color(0xFFD8E3F5),
    tertiary = Color(0xFFFF9876),
    onTertiary = Color(0xFF451606),
    tertiaryContainer = Color(0xFF562516),
    onTertiaryContainer = Color(0xFFFFE0D5),
    background = Color(0xFF070A10),
    onBackground = Color(0xFFF1F5FC),
    surface = Color(0xFF121822),
    onSurface = Color(0xFFF1F5FC),
    surfaceVariant = Color(0xFF1C2533),
    onSurfaceVariant = Color(0xFF9FB0CA),
    surfaceContainerLowest = Color(0xFF04060A),
    surfaceContainerLow = Color(0xFF0D131D),
    surfaceContainer = Color(0xFF141C29),
    surfaceContainerHigh = Color(0xFF1B2536),
    surfaceContainerHighest = Color(0xFF243146),
    outline = Color(0xFF4A5B75),
    outlineVariant = Color(0xFF253247),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF46000A),
    errorContainer = Color(0xFF5D141F),
    onErrorContainer = Color(0xFFFFDCE0)
)

// 3. Lavanda (Iris Violet)
private val LavenderLightScheme = lightColorScheme(
    primary = Color(0xFF5B3FC4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E0FF),
    onPrimaryContainer = Color(0xFF21105E),
    secondary = Color(0xFF68588A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE6F7),
    onSecondaryContainer = Color(0xFF241A3B),
    tertiary = Color(0xFFD98C26),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEBD0),
    onTertiaryContainer = Color(0xFF472700),
    background = Color(0xFFF3F0F9),
    onBackground = Color(0xFF171226),
    surface = Color.White,
    onSurface = Color(0xFF171226),
    surfaceVariant = Color(0xFFEAE5F4),
    onSurfaceVariant = Color(0xFF584E6E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9F7FC),
    surfaceContainer = Color(0xFFF1EDF8),
    surfaceContainerHigh = Color(0xFFE8E2F2),
    surfaceContainerHighest = Color(0xFFDFD8EC),
    outline = Color(0xFF7B7094),
    outlineVariant = Color(0xFFD6CEE6),
    error = Color(0xFFD13242),
    onError = Color.White,
    errorContainer = Color(0xFFFFDFE2),
    onErrorContainer = Color(0xFF4A060E)
)

private val LavenderDarkScheme = darkColorScheme(
    primary = Color(0xFFC5B1FF),
    onPrimary = Color(0xFF251159),
    primaryContainer = Color(0xFF332166),
    onPrimaryContainer = Color(0xFFECE5FF),
    secondary = Color(0xFFBDB1D8),
    onSecondary = Color(0xFF211834),
    secondaryContainer = Color(0xFF241C33),
    onSecondaryContainer = Color(0xFFE5DDF5),
    tertiary = Color(0xFFF7BE62),
    onTertiary = Color(0xFF422700),
    tertiaryContainer = Color(0xFF52350B),
    onTertiaryContainer = Color(0xFFFFEAC9),
    background = Color(0xFF09070F),
    onBackground = Color(0xFFF4F1FA),
    surface = Color(0xFF15121F),
    onSurface = Color(0xFFF4F1FA),
    surfaceVariant = Color(0xFF201C2E),
    onSurfaceVariant = Color(0xFFAEA2C4),
    surfaceContainerLowest = Color(0xFF05040A),
    surfaceContainerLow = Color(0xFF100D19),
    surfaceContainer = Color(0xFF181424),
    surfaceContainerHigh = Color(0xFF201B30),
    surfaceContainerHighest = Color(0xFF2A243D),
    outline = Color(0xFF574C6E),
    outlineVariant = Color(0xFF2D263E),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF46000A),
    errorContainer = Color(0xFF5D141F),
    onErrorContainer = Color(0xFFFFDCE0)
)

// 4. Terracota (Mineral Coral / Clay)
private val TerracottaLightScheme = lightColorScheme(
    primary = Color(0xFFB54835),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0D9),
    onPrimaryContainer = Color(0xFF4B1209),
    secondary = Color(0xFF7D554B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF5E5E0),
    onSecondaryContainer = Color(0xFF331B15),
    tertiary = Color(0xFF1E8A7A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFF2EC),
    onTertiaryContainer = Color(0xFF043830),
    background = Color(0xFFF8F1EE),
    onBackground = Color(0xFF231411),
    surface = Color.White,
    onSurface = Color(0xFF231411),
    surfaceVariant = Color(0xFFF2E5E0),
    onSurfaceVariant = Color(0xFF694F49),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCF7F5),
    surfaceContainer = Color(0xFFF6ECE8),
    surfaceContainerHigh = Color(0xFFEFE1DC),
    surfaceContainerHighest = Color(0xFFE7D6CF),
    outline = Color(0xFF8C7069),
    outlineVariant = Color(0xFFE0CFC9),
    error = Color(0xFFC5283D),
    onError = Color.White,
    errorContainer = Color(0xFFFFDFE2),
    onErrorContainer = Color(0xFF4A060E)
)

private val TerracottaDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB099),
    onPrimary = Color(0xFF47160C),
    primaryContainer = Color(0xFF5A251A),
    onPrimaryContainer = Color(0xFFFFE2D9),
    secondary = Color(0xFFD6B4AA),
    onSecondary = Color(0xFF2E1A15),
    secondaryContainer = Color(0xFF2C1B17),
    onSecondaryContainer = Color(0xFFF2DDD7),
    tertiary = Color(0xFF78D8C9),
    onTertiary = Color(0xFF003730),
    tertiaryContainer = Color(0xFF124D45),
    onTertiaryContainer = Color(0xFFD0F4EE),
    background = Color(0xFF0F0807),
    onBackground = Color(0xFFF9F1EF),
    surface = Color(0xFF1B1210),
    onSurface = Color(0xFFF9F1EF),
    surfaceVariant = Color(0xFF291C19),
    onSurfaceVariant = Color(0xFFC4A7A0),
    surfaceContainerLowest = Color(0xFF090404),
    surfaceContainerLow = Color(0xFF150E0C),
    surfaceContainer = Color(0xFF1E1412),
    surfaceContainerHigh = Color(0xFF271B18),
    surfaceContainerHighest = Color(0xFF332420),
    outline = Color(0xFF6B524C),
    outlineVariant = Color(0xFF3A2925),
    error = Color(0xFFFF7A88),
    onError = Color(0xFF46000A),
    errorContainer = Color(0xFF5D141F),
    onErrorContainer = Color(0xFFFFDCE0)
)

// Distinct Project Category Swatches
val ProjectAccentColors = listOf(
    Color(0xFF0E8A94),
    Color(0xFFE67822),
    Color(0xFF5E6AD2),
    Color(0xFF10B981),
    Color(0xFFD97706),
    Color(0xFFD9537B),
    Color(0xFF2563EB),
    Color(0xFF65A30D)
)
