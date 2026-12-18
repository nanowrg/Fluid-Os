package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Composable
fun FluidOsTheme(
    themeStyle: FluidThemeStyle = FluidThemeStyle.BRUTALIST,
    appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.AUTO,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearanceMode) {
        ThemeAppearanceMode.AUTO -> systemDark
        ThemeAppearanceMode.LIGHT -> false
        ThemeAppearanceMode.DARK -> true
    }

    val targetScheme = when (themeStyle) {
        FluidThemeStyle.BRUTALIST -> if (isDark) BrutalistDarkScheme else BrutalistLightScheme
        FluidThemeStyle.MINIMALIST -> if (isDark) MinimalistDarkScheme else MinimalistLightScheme
        FluidThemeStyle.CYBERPUNK -> if (isDark) CyberpunkDarkScheme else CyberpunkLightScheme
    }

    val animSpec = tween<Color>(durationMillis = 360)
    val primary by animateColorAsState(targetScheme.primary, animSpec, label = "primary")
    val onPrimary by animateColorAsState(targetScheme.onPrimary, animSpec, label = "onPrimary")
    val primaryContainer by animateColorAsState(targetScheme.primaryContainer, animSpec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(targetScheme.onPrimaryContainer, animSpec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(targetScheme.secondary, animSpec, label = "secondary")
    val onSecondary by animateColorAsState(targetScheme.onSecondary, animSpec, label = "onSecondary")
    val secondaryContainer by animateColorAsState(targetScheme.secondaryContainer, animSpec, label = "secondaryContainer")
    val onSecondaryContainer by animateColorAsState(targetScheme.onSecondaryContainer, animSpec, label = "onSecondaryContainer")
    val tertiary by animateColorAsState(targetScheme.tertiary, animSpec, label = "tertiary")
    val onTertiary by animateColorAsState(targetScheme.onTertiary, animSpec, label = "onTertiary")
    val tertiaryContainer by animateColorAsState(targetScheme.tertiaryContainer, animSpec, label = "tertiaryContainer")
    val onTertiaryContainer by animateColorAsState(targetScheme.onTertiaryContainer, animSpec, label = "onTertiaryContainer")
    val background by animateColorAsState(targetScheme.background, animSpec, label = "background")
    val onBackground by animateColorAsState(targetScheme.onBackground, animSpec, label = "onBackground")
    val surface by animateColorAsState(targetScheme.surface, animSpec, label = "surface")
    val onSurface by animateColorAsState(targetScheme.onSurface, animSpec, label = "onSurface")
    val surfaceVariant by animateColorAsState(targetScheme.surfaceVariant, animSpec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(targetScheme.onSurfaceVariant, animSpec, label = "onSurfaceVariant")
    val surfaceContainerLowest by animateColorAsState(targetScheme.surfaceContainerLowest, animSpec, label = "scl")
    val surfaceContainerLow by animateColorAsState(targetScheme.surfaceContainerLow, animSpec, label = "scl2")
    val surfaceContainer by animateColorAsState(targetScheme.surfaceContainer, animSpec, label = "sc")
    val surfaceContainerHigh by animateColorAsState(targetScheme.surfaceContainerHigh, animSpec, label = "sch")
    val surfaceContainerHighest by animateColorAsState(targetScheme.surfaceContainerHighest, animSpec, label = "sch2")
    val outline by animateColorAsState(targetScheme.outline, animSpec, label = "outline")
    val outlineVariant by animateColorAsState(targetScheme.outlineVariant, animSpec, label = "outlineVariant")
    val error by animateColorAsState(targetScheme.error, animSpec, label = "error")
    val onError by animateColorAsState(targetScheme.onError, animSpec, label = "onError")

    val animatedColorScheme: ColorScheme = targetScheme.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError
    )

    val cardCorner by animateDpAsState(
        targetValue = when (themeStyle) {
            FluidThemeStyle.BRUTALIST -> 0.dp
            FluidThemeStyle.MINIMALIST -> 26.dp
            FluidThemeStyle.CYBERPUNK -> 14.dp
        },
        animationSpec = tween(320),
        label = "cardCorner"
    )
    val chipCorner by animateDpAsState(
        targetValue = when (themeStyle) {
            FluidThemeStyle.BRUTALIST -> 0.dp
            FluidThemeStyle.MINIMALIST -> 24.dp
            FluidThemeStyle.CYBERPUNK -> 6.dp
        },
        animationSpec = tween(320),
        label = "chipCorner"
    )
    val buttonCorner by animateDpAsState(
        targetValue = when (themeStyle) {
            FluidThemeStyle.BRUTALIST -> 0.dp
            FluidThemeStyle.MINIMALIST -> 20.dp
            FluidThemeStyle.CYBERPUNK -> 10.dp
        },
        animationSpec = tween(320),
        label = "buttonCorner"
    )
    val borderWidth by animateDpAsState(
        targetValue = when (themeStyle) {
            FluidThemeStyle.BRUTALIST -> 2.5.dp
            FluidThemeStyle.MINIMALIST -> 0.8.dp
            FluidThemeStyle.CYBERPUNK -> 1.5.dp
        },
        animationSpec = tween(320),
        label = "borderWidth"
    )
    val shadowOffset by animateDpAsState(
        targetValue = when (themeStyle) {
            FluidThemeStyle.BRUTALIST -> 5.dp
            FluidThemeStyle.MINIMALIST -> 0.dp
            FluidThemeStyle.CYBERPUNK -> 3.dp
        },
        animationSpec = tween(320),
        label = "shadowOffset"
    )

    val tokens = when (themeStyle) {
        FluidThemeStyle.BRUTALIST -> FluidDesignTokens(
            style = themeStyle,
            isDark = isDark,
            cardCornerRadius = cardCorner,
            chipCornerRadius = chipCorner,
            buttonCornerRadius = buttonCorner,
            borderWidth = borderWidth,
            shadowOffset = shadowOffset,
            borderColor = outline,
            hardShadowColor = if (isDark) Color(0xFFD9FF00) else Color(0xFF0D0D0D),
            priorityUrgentColor = Color(0xFFFF3B00),
            priorityHighColor = if (isDark) Color(0xFFD9FF00) else Color(0xFF0D0D0D),
            priorityMediumColor = if (isDark) Color(0xFFA3A39B) else Color(0xFF52524C),
            priorityLowColor = if (isDark) Color(0xFF6B6B64) else Color(0xFF8A8A82),
            successColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
            warningColor = if (isDark) Color(0xFFFACC15) else Color(0xFFD97706),
            animationDurationMs = 150,
            springDamping = Spring.DampingRatioNoBouncy,
            springStiffness = Spring.StiffnessHigh,
            uppercaseHeaders = true
        )

        FluidThemeStyle.MINIMALIST -> FluidDesignTokens(
            style = themeStyle,
            isDark = isDark,
            cardCornerRadius = cardCorner,
            chipCornerRadius = chipCorner,
            buttonCornerRadius = buttonCorner,
            borderWidth = borderWidth,
            shadowOffset = shadowOffset,
            borderColor = outlineVariant.copy(alpha = 0.7f),
            hardShadowColor = Color.Transparent,
            priorityUrgentColor = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
            priorityHighColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
            priorityMediumColor = primary,
            priorityLowColor = onSurfaceVariant,
            successColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
            warningColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
            animationDurationMs = 340,
            springDamping = Spring.DampingRatioLowBouncy,
            springStiffness = Spring.StiffnessMediumLow,
            uppercaseHeaders = false
        )

        FluidThemeStyle.CYBERPUNK -> FluidDesignTokens(
            style = themeStyle,
            isDark = isDark,
            cardCornerRadius = cardCorner,
            chipCornerRadius = chipCorner,
            buttonCornerRadius = buttonCorner,
            borderWidth = borderWidth,
            shadowOffset = shadowOffset,
            borderColor = if (isDark) primary.copy(alpha = 0.85f) else primary,
            hardShadowColor = secondary.copy(alpha = if (isDark) 0.48f else 0.28f),
            priorityUrgentColor = Color(0xFFFF2A85),
            priorityHighColor = Color(0xFFFCEE09),
            priorityMediumColor = Color(0xFF00F0FF),
            priorityLowColor = Color(0xFF7B8EC8),
            successColor = Color(0xFF00FF9F),
            warningColor = Color(0xFFFCEE09),
            animationDurationMs = 240,
            springDamping = Spring.DampingRatioMediumBouncy,
            springStiffness = Spring.StiffnessMedium,
            uppercaseHeaders = true
        )
    }

    val typography = when (themeStyle) {
        FluidThemeStyle.BRUTALIST -> BrutalistTypography
        FluidThemeStyle.MINIMALIST -> MinimalistTypography
        FluidThemeStyle.CYBERPUNK -> CyberpunkTypography
    }

    val shapes = when (themeStyle) {
        FluidThemeStyle.BRUTALIST -> Shapes(
            small = RoundedCornerShape(0.dp),
            medium = RoundedCornerShape(0.dp),
            large = RoundedCornerShape(0.dp)
        )
        FluidThemeStyle.MINIMALIST -> Shapes(
            small = RoundedCornerShape(24.dp),
            medium = RoundedCornerShape(26.dp),
            large = RoundedCornerShape(30.dp)
        )
        FluidThemeStyle.CYBERPUNK -> Shapes(
            small = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
            medium = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp, topEnd = 3.dp, bottomStart = 3.dp),
            large = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp, topEnd = 4.dp, bottomStart = 4.dp)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalFluidTokens provides tokens) {
        MaterialTheme(
            colorScheme = animatedColorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
