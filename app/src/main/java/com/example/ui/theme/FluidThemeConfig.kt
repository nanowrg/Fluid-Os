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
 * 4 curated iOS-glass palettes, each providing tailored Light and Dark variants.
 */
enum class FluidThemeStyle(
    val id: String,
    val title: String,
    val lightSwatch: Color,
    val darkSwatch: Color
) {
    PETROL(
        id = "petrol",
        title = "Salvia",
        lightSwatch = Color(0xFF04292E),
        darkSwatch = Color(0xFF8CD0CC)
    ),
    OCEAN(
        id = "ocean",
        title = "Zafiro",
        lightSwatch = Color(0xFF1D4ED8),
        darkSwatch = Color(0xFF8EB8FF)
    ),
    LAVENDER(
        id = "lavender",
        title = "Lavanda",
        lightSwatch = Color(0xFF5B3FC4),
        darkSwatch = Color(0xFFC5B1FF)
    ),
    TERRACOTTA(
        id = "terracotta",
        title = "Terracota",
        lightSwatch = Color(0xFFB54835),
        darkSwatch = Color(0xFFFFB099)
    );

    companion object {
        fun fromId(raw: String?): FluidThemeStyle =
            entries.firstOrNull { it.id == raw } ?: PETROL
    }
}

enum class ThemeAppearanceMode(
    val id: String,
    val label: String
) {
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro"),
    AUTO("auto", "Adaptativo");

    companion object {
        fun fromId(raw: String?): ThemeAppearanceMode =
            entries.firstOrNull { it.id == raw } ?: AUTO
    }
}

@Immutable
data class FluidDesignTokens(
    val style: FluidThemeStyle,
    val isDark: Boolean,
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
    val buttonShape: Shape = RoundedCornerShape(buttonCornerRadius)
)

val LocalFluidTokens = staticCompositionLocalOf {
    FluidDesignTokens(
        style = FluidThemeStyle.PETROL,
        isDark = false,
        cardCornerRadius = 26.dp,
        chipCornerRadius = 50.dp,
        buttonCornerRadius = 50.dp,
        borderWidth = 0.9.dp,
        borderColor = Color(0xFF04292E).copy(alpha = 0.08f),
        accentSolid = PetrolDeep,
        onAccentSolid = Color.White,
        petrolAccent = PetrolDeep,
        ringAccentWarm = WarmRingOrange,
        backdropBase = Color(0xFFEEF3F2),
        backdropTopRight = Color(0xFFFFFFFF),
        backdropBottomLeft = Color(0xFFE0EAE8),
        backdropDeepCorner = Color(0xFFD3E1DF),
        glassFill = Color.White.copy(alpha = 0.84f),
        glassFillStrong = Color.White.copy(alpha = 0.94f),
        glassFillSubtle = Color(0xFF04292E).copy(alpha = 0.05f),
        glassBorderTop = Color.White,
        glassBorderBottom = Color(0xFF04292E).copy(alpha = 0.09f),
        heroTextColor = Color(0xFF0B1F22),
        heroSubTextColor = Color(0xFF4A6063),
        priorityUrgentColor = Color(0xFFD13242),
        priorityHighColor = Color(0xFFE67822),
        priorityMediumColor = PetrolDeep,
        priorityLowColor = Color(0xFF536A6E),
        successColor = Color(0xFF158A68),
        warningColor = Color(0xFFD97706),
        animationDurationMs = 200,
        springDamping = Spring.DampingRatioLowBouncy,
        springStiffness = Spring.StiffnessMedium
    )
}
