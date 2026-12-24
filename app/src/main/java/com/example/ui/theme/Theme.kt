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

    val isDynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // ALL 3 modes (Claro, Oscuro, Dinámico) adapt automatically to the user's wallpaper on Android 12+.
    // Oscuro enforces true OLED black base surfaces while keeping dynamic wallpaper accent tokens.
    val targetScheme: ColorScheme = remember(isDark, isDynamicSupported, context) {
        if (isDynamicSupported) {
            if (isDark) {
                dynamicDarkColorScheme(context).copy(
                    background = Color(0xFF000000),
                    surface = Color(0xFF0D0D10),
                    surfaceContainerLowest = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF09090C),
                    surfaceContainer = Color(0xFF121216),
                    surfaceContainerHigh = Color(0xFF1A1A1F),
                    surfaceContainerHighest = Color(0xFF24242B)
                )
            } else {
                dynamicLightColorScheme(context).copy(
                    background = Color(0xFFF3F3F7),
                    surface = Color(0xFFFFFFFF),
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFF8F8FC),
                    surfaceContainer = Color(0xFFF1F1F6),
                    surfaceContainerHigh = Color(0xFFE9E9F0),
                    surfaceContainerHighest = Color(0xFFDFDFE8)
                )
            }
        } else {
            if (isDark) NeutralIosDarkScheme else NeutralIosLightScheme
        }
    }

    val animSpec = remember { tween<Color>(durationMillis = 240) }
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

    val backdropPalette = remember(isDark, targetScheme) {
        if (isDark) {
            PaletteBackdropColors(
                base = Color(0xFF000000),
                topRight = targetScheme.primary.copy(alpha = 0.24f),
                bottomLeft = targetScheme.secondary.copy(alpha = 0.18f),
                deepCorner = Color(0xFF000000),
                accentSolid = targetScheme.primary,
                onAccentSolid = targetScheme.onPrimary,
                ringAccent = targetScheme.tertiary
            )
        } else {
            PaletteBackdropColors(
                base = targetScheme.background,
                topRight = Color.White,
                bottomLeft = targetScheme.primaryContainer.copy(alpha = 0.65f),
                deepCorner = targetScheme.secondaryContainer.copy(alpha = 0.55f),
                accentSolid = targetScheme.primary,
                onAccentSolid = targetScheme.onPrimary,
                ringAccent = targetScheme.tertiary
            )
        }
    }

    val tokens = remember(isDark, isDynamicSupported, primary, onSurfaceVariant, backdropPalette) {
        FluidDesignTokens(
            isDark = isDark,
            isDynamicColorActive = isDynamicSupported,
            cardCornerRadius = 28.dp,
            chipCornerRadius = 50.dp,
            buttonCornerRadius = 50.dp,
            borderWidth = 0.85.dp,
            borderColor = if (isDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.08f),
            accentSolid = backdropPalette.accentSolid,
            onAccentSolid = backdropPalette.onAccentSolid,
            petrolAccent = backdropPalette.accentSolid,
            ringAccentWarm = backdropPalette.ringAccent,
            backdropBase = backdropPalette.base,
            backdropTopRight = backdropPalette.topRight,
            backdropBottomLeft = backdropPalette.bottomLeft,
            backdropDeepCorner = backdropPalette.deepCorner,
            glassFill = if (isDark) Color(0xFF141418).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.74f),
            glassFillStrong = if (isDark) Color(0xFF1C1C22).copy(alpha = 0.84f) else Color.White.copy(alpha = 0.88f),
            glassFillSubtle = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.04f),
            glassBorderTop = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.96f),
            glassBorderBottom = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.07f),
            heroTextColor = targetScheme.onBackground,
            heroSubTextColor = targetScheme.onSurfaceVariant,
            priorityUrgentColor = if (isDark) Color(0xFFFF453A) else Color(0xFFFF3B30),
            priorityHighColor = if (isDark) WarmRingAmber else WarmRingOrange,
            priorityMediumColor = primary,
            priorityLowColor = onSurfaceVariant,
            successColor = if (isDark) Color(0xFF30D158) else Color(0xFF28A745),
            warningColor = if (isDark) WarmRingAmber else WarmRingOrange,
            animationDurationMs = 220,
            springDamping = Spring.DampingRatioLowBouncy,
            springStiffness = Spring.StiffnessMediumLow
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

    CompositionLocalProvider(
        LocalFluidTokens provides tokens,
        androidx.compose.material3.LocalContentColor provides animatedColorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = animatedColorScheme,
            typography = ExpressiveTypography,
            shapes = expressiveShapes,
            content = content
        )
    }
}
