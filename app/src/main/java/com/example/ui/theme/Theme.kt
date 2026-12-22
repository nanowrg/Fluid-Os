package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Composable
fun FluidOsTheme(
    themeStyle: FluidThemeStyle = FluidThemeStyle.PETROL,
    appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearanceMode) {
        ThemeAppearanceMode.AUTO -> systemDark
        ThemeAppearanceMode.LIGHT -> false
        ThemeAppearanceMode.DARK -> true
    }

    val useDynamicColors = appearanceMode == ThemeAppearanceMode.AUTO &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val targetScheme: ColorScheme = remember(themeStyle, isDark, useDynamicColors, context) {
        if (useDynamicColors) {
            if (isDark) {
                // Keep native Material You accent tokens while enforcing true OLED dark surfaces
                dynamicDarkColorScheme(context).copy(
                    background = Color(0xFF000000),
                    surface = Color(0xFF0E0E11),
                    surfaceContainerLowest = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF08080A),
                    surfaceContainer = Color(0xFF101013),
                    surfaceContainerHigh = Color(0xFF17171B),
                    surfaceContainerHighest = Color(0xFF212126)
                )
            } else {
                dynamicLightColorScheme(context)
            }
        } else {
            colorSchemeForPalette(themeStyle, isDark)
        }
    }

    val animSpec = remember { tween<Color>(durationMillis = 220) }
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
    val errorContainer by animateColorAsState(targetScheme.errorContainer, animSpec, label = "errorContainer")
    val onErrorContainer by animateColorAsState(targetScheme.onErrorContainer, animSpec, label = "onErrorContainer")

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
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer
    )

    val backdropPalette = remember(themeStyle, isDark, useDynamicColors, targetScheme) {
        if (useDynamicColors) {
            if (isDark) {
                PaletteBackdropColors(
                    base = Color(0xFF000000),
                    topRight = Color(0xFF0A0A0D),
                    bottomLeft = Color(0xFF050507),
                    deepCorner = Color(0xFF000000),
                    accentSolid = targetScheme.primary,
                    onAccentSolid = targetScheme.onPrimary,
                    ringAccent = targetScheme.tertiary
                )
            } else {
                PaletteBackdropColors(
                    base = targetScheme.background,
                    topRight = Color.White,
                    bottomLeft = targetScheme.surfaceContainerHigh,
                    deepCorner = targetScheme.surfaceContainerHighest,
                    accentSolid = targetScheme.primary,
                    onAccentSolid = targetScheme.onPrimary,
                    ringAccent = targetScheme.tertiary
                )
            }
        } else {
            paletteBackdropColors(themeStyle, isDark)
        }
    }

    val tokens = remember(themeStyle, isDark, primary, onSurfaceVariant, backdropPalette) {
        FluidDesignTokens(
            style = themeStyle,
            isDark = isDark,
            cardCornerRadius = 26.dp,
            chipCornerRadius = 50.dp,
            buttonCornerRadius = 50.dp,
            borderWidth = 0.9.dp,
            borderColor = if (isDark) Color.White.copy(alpha = 0.10f) else backdropPalette.accentSolid.copy(alpha = 0.10f),
            accentSolid = backdropPalette.accentSolid,
            onAccentSolid = backdropPalette.onAccentSolid,
            petrolAccent = backdropPalette.accentSolid,
            ringAccentWarm = backdropPalette.ringAccent,
            backdropBase = backdropPalette.base,
            backdropTopRight = backdropPalette.topRight,
            backdropBottomLeft = backdropPalette.bottomLeft,
            backdropDeepCorner = backdropPalette.deepCorner,
            glassFill = if (isDark) Color(0xFF101013).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.86f),
            glassFillStrong = if (isDark) Color(0xFF18181C).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.95f),
            glassFillSubtle = if (isDark) Color.White.copy(alpha = 0.06f) else backdropPalette.accentSolid.copy(alpha = 0.055f),
            glassBorderTop = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.98f),
            glassBorderBottom = if (isDark) Color.White.copy(alpha = 0.04f) else backdropPalette.accentSolid.copy(alpha = 0.09f),
            heroTextColor = targetScheme.onBackground,
            heroSubTextColor = targetScheme.onSurfaceVariant,
            priorityUrgentColor = if (isDark) Color(0xFFFF6B7A) else Color(0xFFD13242),
            priorityHighColor = if (isDark) WarmRingAmber else Color(0xFFE67822),
            priorityMediumColor = primary,
            priorityLowColor = onSurfaceVariant,
            successColor = if (isDark) Color(0xFF4BD4A5) else Color(0xFF158A68),
            warningColor = if (isDark) WarmRingAmber else Color(0xFFD97706),
            animationDurationMs = 200,
            springDamping = Spring.DampingRatioLowBouncy,
            springStiffness = Spring.StiffnessMedium
        )
    }

    val expressiveShapes = remember {
        Shapes(
            small = RoundedCornerShape(18.dp),
            medium = RoundedCornerShape(24.dp),
            large = RoundedCornerShape(30.dp)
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
            typography = ExpressiveTypography,
            shapes = expressiveShapes,
            content = content
        )
    }
}
