package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.data.model.BioEnergyLevel
import com.example.data.model.PriorityLevel
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LocalFluidContentPadding = compositionLocalOf { PaddingValues(0.dp) }

private val ES_LOCALE: Locale = Locale.forLanguageTag("es-ES")
private val SHORT_DATE_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM · HH:mm", ES_LOCALE)
}
private val FULL_DATE_FORMATTER = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM yyyy · HH:mm", ES_LOCALE)
}

fun formatShortDateEs(millis: Long): String =
    SHORT_DATE_FORMATTER.get()?.format(Date(millis)).orEmpty()

fun formatFullDateEs(millis: Long): String =
    FULL_DATE_FORMATTER.get()?.format(Date(millis)).orEmpty()

@Composable
fun FluidBackdrop(
    modifier: Modifier = Modifier,
    bioEnergyLevel: BioEnergyLevel = BioEnergyLevel.BALANCED,
    isFocusActive: Boolean = false
) {
    val tokens = LocalFluidTokens.current
    val bgBase = tokens.backdropBase
    val bgTopRight = tokens.backdropTopRight
    val bgBottomLeft = tokens.backdropBottomLeft
    val accent = tokens.accentSolid
    val secondary = MaterialTheme.colorScheme.secondary

    // Completely static, seamless edge-to-edge surface gradient (zero clipped blur layers or animated drift).
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBase)
            .drawWithCache {
                val seamlessWash = if (tokens.isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black,
                            Color(0xFF050507),
                            Color.Black
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            bgTopRight,
                            bgBase,
                            bgBottomLeft
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                }
                val topRightGlow = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (tokens.isDark) 0.08f else 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.maxDimension * 0.72f
                )
                val bottomLeftGlow = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = if (tokens.isDark) 0.05f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.90f),
                    radius = size.maxDimension * 0.68f
                )
                onDrawBehind {
                    drawRect(brush = seamlessWash)
                    drawRect(brush = topRightGlow)
                    drawRect(brush = bottomLeftGlow)
                }
            }
    )
}

@Composable
fun FluidCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentBorderColor: Color? = null,
    accentTintColor: Color? = null,
    pulseAccent: Boolean = false,
    pulseColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val shape = tokens.cardShape
    val useCustomTint = containerColor != MaterialTheme.colorScheme.surface

    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceMid = MaterialTheme.colorScheme.surfaceContainer
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow

    val pulseProgress = if (pulseAccent) {
        val transition = rememberInfiniteTransition(label = "cardPulseGlow")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cardPulseValue"
        )
        value
    } else 0f

    val resolvedPulseColor = pulseColor ?: accentBorderColor ?: tokens.accentSolid

    // Translucent Liquid Glass frosted gradient allowing subtle ambient vibrancy through
    val glassBrush = remember(tokens.isDark, useCustomTint, containerColor, surfaceHigh, surfaceMid, surfaceLow) {
        if (useCustomTint) {
            Brush.linearGradient(
                colors = listOf(
                    containerColor.copy(alpha = if (tokens.isDark) 0.84f else 0.84f),
                    containerColor.copy(alpha = if (tokens.isDark) 0.72f else 0.72f)
                )
            )
        } else if (tokens.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    surfaceHigh.copy(alpha = 0.80f),
                    surfaceMid.copy(alpha = 0.76f),
                    surfaceLow.copy(alpha = 0.86f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color.White.copy(alpha = 0.76f),
                    surfaceLow.copy(alpha = 0.74f)
                )
            )
        }
    }

    // Diagonal specular rim highlight — visibly pulses when pulseAccent = true
    val borderBrush = if (pulseAccent) {
        val rimAlphaTop = 0.20f + 0.76f * pulseProgress
        val rimAlphaMid = 0.06f + 0.34f * pulseProgress
        val rimAlphaBottom = 0.14f + 0.52f * pulseProgress
        Brush.linearGradient(
            colors = listOf(
                resolvedPulseColor.copy(alpha = rimAlphaTop),
                resolvedPulseColor.copy(alpha = rimAlphaMid),
                resolvedPulseColor.copy(alpha = rimAlphaBottom)
            )
        )
    } else remember(accentBorderColor, tokens.isDark, tokens.glassBorderTop, tokens.glassBorderBottom) {
        if (accentBorderColor != null) {
            Brush.linearGradient(
                colors = listOf(
                    accentBorderColor,
                    accentBorderColor.copy(alpha = 0.35f),
                    accentBorderColor.copy(alpha = 0.65f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    tokens.glassBorderTop,
                    if (tokens.isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.38f),
                    tokens.glassBorderBottom
                )
            )
        }
    }
    val borderWidth = when {
        pulseAccent -> (1.0f + 0.6f * pulseProgress).dp
        accentBorderColor != null -> 1.3.dp
        else -> tokens.borderWidth
    }

    // Subtle internal specular sheen across the upper edge + optional corner wash + pulsing glow wash
    val glassSheenModifier = Modifier.drawWithCache {
        val topSheen = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.075f else 0.42f),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.34f
        )
        val wash = accentTintColor?.let {
            Brush.radialGradient(
                colors = listOf(it, Color.Transparent),
                center = Offset(size.width * 0.90f, 0f),
                radius = size.maxDimension * 0.88f
            )
        }
        val pulseWash = if (pulseAccent) {
            Brush.radialGradient(
                colors = listOf(resolvedPulseColor, Color.Transparent),
                center = Offset(size.width * 0.5f, 0f),
                radius = size.maxDimension * 0.95f
            )
        } else null
        onDrawBehind {
            drawRect(brush = topSheen)
            if (wash != null) {
                drawRect(brush = wash)
            }
            if (pulseWash != null) {
                drawRect(
                    brush = pulseWash,
                    alpha = (if (tokens.isDark) 0.18f else 0.12f) * pulseProgress
                )
            }
        }
    }

    val defaultTextColor = MaterialTheme.colorScheme.onSurface

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
            targetValue = if (isPressed) 0.974f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "cardPressScale"
        )
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            interactionSource = interactionSource,
            modifier = modifier
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(shape)
                .background(brush = glassBrush)
                .then(glassSheenModifier)
                .border(width = borderWidth, brush = borderBrush, shape = shape),
            shape = shape,
            color = Color.Transparent,
            contentColor = defaultTextColor,
            tonalElevation = 0.dp,
            shadowElevation = if (tokens.isDark) 0.dp else 3.dp
        ) {
            Box(content = content)
        }
    } else {
        CompositionLocalProvider(LocalContentColor provides defaultTextColor) {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(brush = glassBrush)
                    .then(glassSheenModifier)
                    .border(width = borderWidth, brush = borderBrush, shape = shape),
                content = content
            )
        }
    }
}

@Composable
fun FluidSectionDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
fun PriorityBadge(
    priority: PriorityLevel,
    score: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val badgeColor = when (priority) {
        PriorityLevel.URGENT -> tokens.priorityUrgentColor
        PriorityLevel.HIGH -> tokens.priorityHighColor
        PriorityLevel.MEDIUM -> tokens.priorityMediumColor
        PriorityLevel.LOW -> tokens.priorityLowColor
    }
    val textColor = when {
        tokens.isDark && priority == PriorityLevel.MEDIUM -> MaterialTheme.colorScheme.onPrimary
        tokens.isDark && priority == PriorityLevel.HIGH -> Color(0xFF1F1600)
        tokens.isDark && priority == PriorityLevel.URGENT -> Color(0xFF2E0410)
        else -> Color.White
    }

    Row(
        modifier = modifier
            .background(badgeColor, tokens.chipShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${priority.labelEs} · $score",
            style = MaterialTheme.typography.labelSmall,
            color = textColor
        )
    }
}

@Composable
fun ProjectPill(
    name: String,
    colorIndex: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val swatch = ProjectAccentColors[colorIndex.coerceIn(0, ProjectAccentColors.lastIndex)]
    val shape = tokens.chipShape

    Row(
        modifier = modifier
            .background(
                color = swatch.copy(alpha = if (tokens.isDark) 0.18f else 0.11f),
                shape = shape
            )
            .border(
                width = 1.dp,
                color = swatch.copy(alpha = 0.45f),
                shape = shape
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(swatch, CircleShape)
        )
        Text(
            text = name.ifBlank { "General" },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ThemeAccentBar(
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(4.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(color)
    )
}

data class ProjectIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

val ProjectIconOptions = listOf(
    ProjectIconOption("spark", "Idea", Icons.Outlined.AutoAwesome),
    ProjectIconOption("rocket", "Startup", Icons.Outlined.RocketLaunch),
    ProjectIconOption("code", "Tech", Icons.Outlined.Code),
    ProjectIconOption("bolt", "Foco", Icons.Outlined.Bolt),
    ProjectIconOption("brush", "Diseño", Icons.Outlined.Brush),
    ProjectIconOption("work", "Trabajo", Icons.Outlined.WorkOutline),
    ProjectIconOption("fitness", "Salud", Icons.Outlined.FitnessCenter),
    ProjectIconOption("home", "Hogar", Icons.Outlined.Home),
    ProjectIconOption("school", "Estudio", Icons.Outlined.School),
    ProjectIconOption("folder", "General", Icons.Outlined.Folder)
)

fun projectIconForKey(key: String): ImageVector =
    ProjectIconOptions.firstOrNull { it.key == key }?.icon ?: Icons.Outlined.AutoAwesome
