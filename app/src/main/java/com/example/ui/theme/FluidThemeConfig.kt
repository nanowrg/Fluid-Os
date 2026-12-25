package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 3 clean Material You appearance modes — all adapt automatically to the user's
 * wallpaper on Android 12+ via dynamic color schemes.
 */
enum class ThemeAppearanceMode(
    val id: String,
    val label: String
) {
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro"),
    AUTO("auto", "Dinámico");

    companion object {
        fun fromId(raw: String?): ThemeAppearanceMode =
            entries.firstOrNull { it.id == raw } ?: AUTO
    }
}

@Immutable
data class FluidDesignTokens(
    val isDark: Boolean,
    val isDynamicColorActive: Boolean,
    val cardCornerRadius: Dp,
    val chipCornerRadius: Dp,
    val buttonCornerRadius: Dp,
    val borderWidth: Dp,
    val borderColor: Color,
    val accentSolid: Color,
    val onAccentSolid: Color,
    val petrolAccent: Color,
    val ringAccentWarm: Color,
    val backdropBase: Color,
    val backdropTopRight: Color,
    val backdropBottomLeft: Color,
    val backdropDeepCorner: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassFillSubtle: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val heroTextColor: Color,
    val heroSubTextColor: Color,
    val priorityUrgentColor: Color,
    val priorityHighColor: Color,
    val priorityMediumColor: Color,
    val priorityLowColor: Color,
    val successColor: Color,
    val warningColor: Color,
    val animationDurationMs: Int,
    val springDamping: Float,
    val springStiffness: Float,
    val cardShape: Shape = RoundedCornerShape(cardCornerRadius),
    val chipShape: Shape = RoundedCornerShape(50),
    val buttonShape: Shape = RoundedCornerShape(buttonCornerRadius),
    // Official Apple HIG semantic tokens
    val labelPrimary: Color = Color(0xFF000000),
    val labelSecondary: Color = IosLabelSecondaryLight,
    val labelTertiary: Color = IosLabelTertiaryLight,
    val separatorColor: Color = IosSeparatorLight,
    val opaqueSeparatorColor: Color = IosOpaqueSeparatorLight,
    val fillPrimary: Color = IosFillPrimaryLight,
    val fillSecondary: Color = IosFillSecondaryLight,
    val fillTertiary: Color = IosFillTertiaryLight,
    val fillQuaternary: Color = IosFillQuaternaryLight,
    val elevatedSurface: Color = Color(0xFFFFFFFF),
    val sheetScrimColor: Color = Color(0x4D000000),
    val switchActiveColor: Color = IosSystemGreenLight,
    val sheetShape: Shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
    val groupedInsetShape: Shape = RoundedCornerShape(22.dp)
)

val LocalFluidTokens = staticCompositionLocalOf {
    FluidDesignTokens(
        isDark = false,
        isDynamicColorActive = false,
        cardCornerRadius = 24.dp,
        chipCornerRadius = 50.dp,
        buttonCornerRadius = 50.dp,
        borderWidth = 0.75.dp,
        borderColor = IosSeparatorLight,
        accentSolid = IosSystemBlueLight,
        onAccentSolid = Color.White,
        petrolAccent = IosSystemBlueLight,
        ringAccentWarm = WarmRingOrange,
        backdropBase = Color(0xFFF2F2F7),
        backdropTopRight = Color(0xFFFFFFFF),
        backdropBottomLeft = Color(0xFFE5E5EA),
        backdropDeepCorner = Color(0xFFD1D1D6),
        glassFill = Color.White.copy(alpha = 0.78f),
        glassFillStrong = Color.White.copy(alpha = 0.90f),
        glassFillSubtle = IosFillQuaternaryLight,
        glassBorderTop = Color.White.copy(alpha = 0.95f),
        glassBorderBottom = Color.Black.copy(alpha = 0.08f),
        heroTextColor = IosLabelPrimaryLight,
        heroSubTextColor = Color(0xFF636366),
        priorityUrgentColor = IosSystemRedLight,
        priorityHighColor = WarmRingOrange,
        priorityMediumColor = IosSystemBlueLight,
        priorityLowColor = Color(0xFF8E8E93),
        successColor = IosSystemGreenLight,
        warningColor = WarmRingOrange,
        animationDurationMs = 200,
        springDamping = Spring.DampingRatioLowBouncy,
        springStiffness = Spring.StiffnessMediumLow
    )
}
