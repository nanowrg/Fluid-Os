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
    val tagline: String
) {
    EXPRESSIVE(
        id = "expressive",
        title = "Material Expressive",
        tagline = "Dynamic Colors del sistema · Formas suaves · Elevación tonal"
    ),
    AMOLED(
        id = "amoled",
        title = "AMOLED Negro Puro",
        tagline = "Negro absoluto #000000 · Acentos dinámicos · Máximo contraste"
    );

    companion object {
        fun fromId(raw: String?): FluidThemeStyle =
            when (raw) {
                AMOLED.id -> AMOLED
                else -> EXPRESSIVE
            }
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
    val isAmoled: Boolean,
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
        style = FluidThemeStyle.EXPRESSIVE,
        isDark = false,
        isAmoled = false,
        cardCornerRadius = 28.dp,
        chipCornerRadius = 50.dp,
        buttonCornerRadius = 20.dp,
        borderWidth = 0.8.dp,
        borderColor = Color(0xFFDCE2EE),
        priorityUrgentColor = Color(0xFFE11D48),
        priorityHighColor = Color(0xFFD97706),
        priorityMediumColor = Color(0xFF1D4ED8),
        priorityLowColor = Color(0xFF64748B),
        successColor = Color(0xFF059669),
        warningColor = Color(0xFFD97706),
        animationDurationMs = 300,
        springDamping = Spring.DampingRatioLowBouncy,
        springStiffness = Spring.StiffnessMediumLow
    )
}
