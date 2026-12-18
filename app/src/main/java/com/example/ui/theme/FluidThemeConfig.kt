package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.CutCornerShape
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
    val tagline: String
) {
    BRUTALIST(
        id = "brutalist",
        title = "Brutalismo Digital",
        tagline = "Bordes 0dp · Sombras sólidas · Grilla tipográfica"
    ),
    MINIMALIST(
        id = "minimalist",
        title = "Minimalista Expressive",
        tagline = "Squircle fluido · Dock flotante · San Francisco"
    ),
    CYBERPUNK(
        id = "cyberpunk",
        title = "Cyberpunk HUD",
        tagline = "Cortes 45° · Láser neón · Telemetría cinética"
    );

    companion object {
        fun fromId(raw: String?): FluidThemeStyle =
            entries.firstOrNull { it.id == raw } ?: BRUTALIST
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
    val shadowOffset: Dp,
    val borderColor: Color,
    val hardShadowColor: Color,
    val priorityUrgentColor: Color,
    val priorityHighColor: Color,
    val priorityMediumColor: Color,
    val priorityLowColor: Color,
    val successColor: Color,
    val warningColor: Color,
    val animationDurationMs: Int,
    val springDamping: Float,
    val springStiffness: Float,
    val uppercaseHeaders: Boolean
) {
    val cardShape: Shape
        get() = when (style) {
            FluidThemeStyle.BRUTALIST -> RoundedCornerShape(0.dp)
            FluidThemeStyle.MINIMALIST -> RoundedCornerShape(cardCornerRadius)
            FluidThemeStyle.CYBERPUNK -> CutCornerShape(
                topStart = 14.dp,
                topEnd = 3.dp,
                bottomEnd = 14.dp,
                bottomStart = 3.dp
            )
        }

    val chipShape: Shape
        get() = when (style) {
            FluidThemeStyle.BRUTALIST -> RoundedCornerShape(0.dp)
            FluidThemeStyle.MINIMALIST -> RoundedCornerShape(50)
            FluidThemeStyle.CYBERPUNK -> CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp)
        }

    val buttonShape: Shape
        get() = when (style) {
            FluidThemeStyle.BRUTALIST -> RoundedCornerShape(0.dp)
            FluidThemeStyle.MINIMALIST -> RoundedCornerShape(buttonCornerRadius)
            FluidThemeStyle.CYBERPUNK -> CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
        }
}

val LocalFluidTokens = staticCompositionLocalOf {
    FluidDesignTokens(
        style = FluidThemeStyle.BRUTALIST,
        isDark = false,
        cardCornerRadius = 0.dp,
        chipCornerRadius = 0.dp,
        buttonCornerRadius = 0.dp,
        borderWidth = 2.5.dp,
        shadowOffset = 5.dp,
        borderColor = Color(0xFF0D0D0D),
        hardShadowColor = Color(0xFF0D0D0D),
        priorityUrgentColor = Color(0xFFFF3B00),
        priorityHighColor = Color(0xFF0D0D0D),
        priorityMediumColor = Color(0xFF525252),
        priorityLowColor = Color(0xFF8A8A8A),
        successColor = Color(0xFF15803D),
        warningColor = Color(0xFFD97706),
        animationDurationMs = 170,
        springDamping = Spring.DampingRatioNoBouncy,
        springStiffness = Spring.StiffnessHigh,
        uppercaseHeaders = true
    )
}
