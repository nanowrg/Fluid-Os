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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Composable
fun FluidOsTheme(
    themeStyle: FluidThemeStyle = FluidThemeStyle.EXPRESSIVE,
    appearanceMode: ThemeAppearanceMode = ThemeAppearanceMode.AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isAmoled = themeStyle == FluidThemeStyle.AMOLED
    val isDark = if (isAmoled) {
        true
    } else {
        when (appearanceMode) {
            ThemeAppearanceMode.AUTO -> systemDark
            ThemeAppearanceMode.LIGHT -> false
            ThemeAppearanceMode.DARK -> true
        }
    }

    val useDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val baseScheme: ColorScheme = when {
        useDynamicColor && isDark -> dynamicDarkColorScheme(context)
        useDynamicColor && !isDark -> dynamicLightColorScheme(context)
        isDark -> ExpressiveDarkScheme
        else -> ExpressiveLightScheme
    }

    val targetScheme: ColorScheme = if (isAmoled) baseScheme.toAmoledPureBlack() else baseScheme

    val animSpec = tween<Color>(durationMillis = 320)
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

    val tokens = FluidDesignTokens(
        style = themeStyle,
        isDark = isDark,
        isAmoled = isAmoled,
        cardCornerRadius = 26.dp,
        chipCornerRadius = 50.dp,
        buttonCornerRadius = 20.dp,
        borderWidth = if (isAmoled) 1.dp else 0.8.dp,
        borderColor = if (isAmoled) Color(0xFF282828) else outlineVariant.copy(alpha = 0.65f),
        priorityUrgentColor = if (isDark) Color(0xFFFB7185) else Color(0xFFE11D48),
        priorityHighColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        priorityMediumColor = primary,
        priorityLowColor = onSurfaceVariant,
        successColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
        warningColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        animationDurationMs = 300,
        springDamping = Spring.DampingRatioLowBouncy,
        springStiffness = Spring.StiffnessMediumLow
    )

    val expressiveShapes = Shapes(
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(30.dp)
    )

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
