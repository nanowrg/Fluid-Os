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
                    background = Color(0xFF000000),            // iOS OLED systemBackground
                    surface = Color(0xFF1C1C1E),               // secondarySystemBackground
                    surfaceContainerLowest = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF121214),
                    surfaceContainer = Color(0xFF1C1C1E),      // secondarySystemBackground
                    surfaceContainerHigh = Color(0xFF2C2C2E),  // tertiarySystemBackground
                    surfaceContainerHighest = Color(0xFF3A3A3C),
                    outlineVariant = IosOpaqueSeparatorDark
                )
            } else {
                dynamicLightColorScheme(context).copy(
                    background = Color(0xFFF2F2F7),            // iOS systemGroupedBackground
                    surface = Color(0xFFFFFFFF),               // secondarySystemGroupedBackground
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFF7F7FA),
                    surfaceContainer = Color(0xFFF2F2F7),
                    surfaceContainerHigh = Color(0xFFE5E5EA),
                    surfaceContainerHighest = Color(0xFFD1D1D6),
                    outlineVariant = IosOpaqueSeparatorLight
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
            cardCornerRadius = 24.dp,
            chipCornerRadius = 50.dp,
            buttonCornerRadius = 50.dp,
            borderWidth = 0.75.dp,
            borderColor = if (isDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.08f),
            accentSolid = backdropPalette.accentSolid,
            onAccentSolid = backdropPalette.onAccentSolid,
            petrolAccent = backdropPalette.accentSolid,
            ringAccentWarm = backdropPalette.ringAccent,
            backdropBase = backdropPalette.base,
            backdropTopRight = backdropPalette.topRight,
            backdropBottomLeft = backdropPalette.bottomLeft,
            backdropDeepCorner = backdropPalette.deepCorner,
            glassFill = if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.74f) else Color.White.copy(alpha = 0.78f),
            glassFillStrong = if (isDark) Color(0xFF2C2C2E).copy(alpha = 0.86f) else Color.White.copy(alpha = 0.90f),
            glassFillSubtle = if (isDark) IosFillQuaternaryDark else IosFillQuaternaryLight,
            glassBorderTop = if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.96f),
            glassBorderBottom = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.07f),
            heroTextColor = targetScheme.onBackground,
            heroSubTextColor = targetScheme.onSurfaceVariant,
            priorityUrgentColor = if (isDark) IosSystemRedDark else IosSystemRedLight,
            priorityHighColor = if (isDark) WarmRingAmber else WarmRingOrange,
            priorityMediumColor = primary,
            priorityLowColor = onSurfaceVariant,
            successColor = if (isDark) IosSystemGreenDark else IosSystemGreenLight,
            warningColor = if (isDark) WarmRingAmber else WarmRingOrange,
            animationDurationMs = 220,
            springDamping = Spring.DampingRatioLowBouncy,
            springStiffness = Spring.StiffnessMediumLow,
            labelPrimary = if (isDark) IosLabelPrimaryDark else IosLabelPrimaryLight,
            labelSecondary = if (isDark) IosLabelSecondaryDark else IosLabelSecondaryLight,
            labelTertiary = if (isDark) IosLabelTertiaryDark else IosLabelTertiaryLight,
            separatorColor = if (isDark) IosSeparatorDark else IosSeparatorLight,
            opaqueSeparatorColor = if (isDark) IosOpaqueSeparatorDark else IosOpaqueSeparatorLight,
            fillPrimary = if (isDark) IosFillPrimaryDark else IosFillPrimaryLight,
            fillSecondary = if (isDark) IosFillSecondaryDark else IosFillSecondaryLight,
            fillTertiary = if (isDark) IosFillTertiaryDark else IosFillTertiaryLight,
            fillQuaternary = if (isDark) IosFillQuaternaryDark else IosFillQuaternaryLight,
            elevatedSurface = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7),
            sheetScrimColor = Color.Black.copy(alpha = if (isDark) 0.56f else 0.30f),
            switchActiveColor = if (isDark) IosSystemGreenDark else IosSystemGreenLight,
            sheetShape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
            groupedInsetShape = RoundedCornerShape(22.dp)
        )
    }

    val expressiveShapes = remember {
        Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(34.dp)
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
