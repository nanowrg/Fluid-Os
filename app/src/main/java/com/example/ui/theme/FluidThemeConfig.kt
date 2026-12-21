package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class FluidThemeStyle(
    val id: String,
    val title: String,
    val tagline: String,
    val swatchLight: Color,
    val swatchDark: Color
) {
    OCEAN(
        id = "ocean",
        title = "Azul",
        tagline = "Cobalto claro y sereno",
        swatchLight = Color(0xFF2855CC),
        swatchDark = Color(0xFFA8C2FF)
    ),
    VIOLET(
        id = "violet",
        title = "Violeta",
        tagline = "Iris expresivo y creativo",
        swatchLight = Color(0xFF6A4BC4),
        swatchDark = Color(0xFFCBB9FF)
    ),
    EMERALD(
        id = "emerald",
        title = "Verde",
        tagline = "Botánico y equilibrado",
        swatchLight = Color(0xFF1F7A54),
        swatchDark = Color(0xFF8CD9B2)
    ),
    CORAL(
        id = "coral",
        title = "Coral",
        tagline = "Cálido, vibrante y cercano",
        swatchLight = Color(0xFFC84B3E),
        swatchDark = Color(0xFFFFB4A9)
    ),
    AMBER(
        id = "amber",
        title = "Ámbar",
        tagline = "Dorado luminoso y enfocado",
        swatchLight = Color(0xFFB86E00),
        swatchDark = Color(0xFFFFCC78)
    ),
    TEAL(
        id = "teal",
        title = "Turquesa",
        tagline = "Fresco, limpio y calmado",
        swatchLight = Color(0xFF0B7478),
        swatchDark = Color(0xFF80D5D8)
    );

    companion object {
        fun fromId(raw: String?): FluidThemeStyle =
            entries.firstOrNull { it.id == raw } ?: OCEAN
    }
}

enum class ThemeAppearanceMode(
    val id: String,
    val label: String
) {
    AUTO("auto", "Automático"),
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro");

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
    val priorityUrgentColor: Color,
    val priorityHighColor: Color,
    val priorityMediumColor: Color,
    val priorityLowColor: Color,
    val successColor: Color,
    val warningColor: Color,
    val animationDurationMs: Int,
    val springDamping: Float,
    val springStiffness: Float
) {
    val cardShape: Shape
        get() = RoundedCornerShape(cardCornerRadius)

    val chipShape: Shape
        get() = RoundedCornerShape(50)

    val buttonShape: Shape
        get() = RoundedCornerShape(buttonCornerRadius)
}

val LocalFluidTokens = staticCompositionLocalOf {
    FluidDesignTokens(
        style = FluidThemeStyle.OCEAN,
        isDark = false,
        cardCornerRadius = 26.dp,
        chipCornerRadius = 50.dp,
        buttonCornerRadius = 20.dp,
        borderWidth = 0.8.dp,
        borderColor = Color(0xFFDCE2EE),
        priorityUrgentColor = Color(0xFFE11D48),
        priorityHighColor = Color(0xFFD97706),
        priorityMediumColor = Color(0xFF2855CC),
        priorityLowColor = Color(0xFF64748B),
        successColor = Color(0xFF059669),
        warningColor = Color(0xFFD97706),
        animationDurationMs = 280,
        springDamping = Spring.DampingRatioLowBouncy,
        springStiffness = Spring.StiffnessMediumLow
    )
}
