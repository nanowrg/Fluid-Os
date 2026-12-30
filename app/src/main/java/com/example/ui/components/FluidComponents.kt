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
    isFocusActive: Boolean = false,
    activeAccentOverride: Color? = null
) {
    val tokens = LocalFluidTokens.current
    val bgBase = if (tokens.isDark) Color(0xFF000000) else tokens.backdropBase
    val bgTopRight = tokens.backdropTopRight
    val bgBottomLeft = tokens.backdropBottomLeft
    val accent = activeAccentOverride ?: tokens.accentSolid
    val secondary = activeAccentOverride ?: MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    // Seamless edge-to-edge AMOLED Material Expressive spatial canvas with adaptive per-app aurora.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBase)
            .drawWithCache {
                val seamlessWash = if (tokens.isDark) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF000000),
                            Color(0xFF000000),
                            Color(0xFF020204)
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
                val topAurora = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
                        tertiary.copy(alpha = if (tokens.isDark) 0.06f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.84f, size.height * 0.04f),
                    radius = size.maxDimension * 0.72f
                )
                val midLeftAurora = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (tokens.isDark) 0.09f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.06f, size.height * 0.36f),
                    radius = size.maxDimension * 0.56f
                )
                val bottomAurora = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = if (tokens.isDark) 0.10f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.32f, size.height * 0.96f),
                    radius = size.maxDimension * 0.68f
                )
                val dotSpacing = 28.dp.toPx()
                val dotRadius = 0.95.dp.toPx()
                val center = Offset(size.width * 0.5f, size.height * 0.45f)
                val maxFadeDist = size.maxDimension * 0.58f
                val arcStroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                val upperArcColor = if (tokens.isDark) Color.White.copy(alpha = 0.055f) else accent.copy(alpha = 0.09f)
                val accentArcColor = accent.copy(alpha = if (tokens.isDark) 0.10f else 0.11f)
                val dotBaseColor = if (tokens.isDark) Color.White else accent

                onDrawBehind {
                    drawRect(brush = seamlessWash)
                    drawRect(brush = topAurora)
                    drawRect(brush = midLeftAurora)
                    drawRect(brush = bottomAurora)

                    // Ultra-subtle spatial micro-dot matrix fading smoothly toward edges
                    var y = dotSpacing * 0.5f
                    while (y < size.height) {
                        var x = dotSpacing * 0.5f
                        while (x < size.width) {
                            val dx = x - center.x
                            val dy = y - center.y
                            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                            val fade = (1f - (dist / maxFadeDist)).coerceIn(0f, 1f)
                            if (fade > 0.08f) {
                                drawCircle(
                                    color = dotBaseColor.copy(alpha = (if (tokens.isDark) 0.065f else 0.055f) * fade),
                                    radius = dotRadius,
                                    center = Offset(x, y)
                                )
                            }
                            x += dotSpacing
                        }
                        y += dotSpacing
                    }

                    // Futuristic orbital horizon arcs (pure vector, zero seam clipping)
                    drawCircle(
                        color = accentArcColor,
                        radius = size.width * 0.92f,
                        center = Offset(size.width * 0.96f, -size.width * 0.34f),
                        style = arcStroke
                    )
                    drawCircle(
                        color = upperArcColor,
                        radius = size.width * 1.18f,
                        center = Offset(size.width * 0.96f, -size.width * 0.34f),
                        style = arcStroke
                    )
                    drawCircle(
                        color = upperArcColor,
                        radius = size.width * 0.98f,
                        center = Offset(-size.width * 0.16f, size.height + size.width * 0.42f),
                        style = arcStroke
                    )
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
    val tertiary = MaterialTheme.colorScheme.tertiary

    val pulseProgress = if (pulseAccent) {
        val transition = rememberInfiniteTransition(label = "cardPulseGlow")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cardPulseValue"
        )
        value
    } else 0f

    val resolvedPulseColor = pulseColor ?: accentBorderColor ?: tokens.accentSolid

    // Multi-layer frosted Spatial Liquid Glass body with chromatic vibrancy
    val glassBrush = remember(tokens.isDark, useCustomTint, containerColor, surfaceHigh, surfaceMid, surfaceLow, tokens.accentSolid) {
        if (useCustomTint) {
            Brush.linearGradient(
                colors = listOf(
                    containerColor.copy(alpha = if (tokens.isDark) 0.86f else 0.86f),
                    containerColor.copy(alpha = if (tokens.isDark) 0.72f else 0.74f)
                )
            )
        } else if (tokens.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    surfaceHigh.copy(alpha = 0.78f),
                    surfaceMid.copy(alpha = 0.66f),
                    surfaceLow.copy(alpha = 0.84f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color.White.copy(alpha = 0.78f),
                    surfaceLow.copy(alpha = 0.78f)
                )
            )
        }
    }

    // Prismatic Liquid Glass rim — subtle breathing sweep when pulsing, crisp sculpted specular otherwise
    val staticBorderBrush = remember(accentBorderColor, tokens.isDark, tokens.accentSolid) {
        if (accentBorderColor != null) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (tokens.isDark) 0.36f else 0.88f),
                    accentBorderColor,
                    accentBorderColor.copy(alpha = 0.32f),
                    accentBorderColor.copy(alpha = 0.68f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    if (tokens.isDark) Color.White.copy(alpha = 0.24f) else Color.White,
                    if (tokens.isDark) tokens.accentSolid.copy(alpha = 0.14f) else tokens.accentSolid.copy(alpha = 0.10f),
                    if (tokens.isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.42f),
                    if (tokens.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)
                )
            )
        }
    }
    val borderBrush = if (pulseAccent) {
        val rimAlphaTop = 0.22f + 0.26f * pulseProgress
        val rimAlphaMid = 0.10f + 0.14f * pulseProgress
        val rimAlphaBottom = 0.12f + 0.18f * pulseProgress
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.24f + 0.14f * pulseProgress else 0.78f + 0.14f * pulseProgress),
                resolvedPulseColor.copy(alpha = rimAlphaTop),
                tertiary.copy(alpha = rimAlphaMid),
                resolvedPulseColor.copy(alpha = rimAlphaBottom)
            )
        )
    } else {
        staticBorderBrush
    }
    val borderWidth = when {
        pulseAccent -> (0.95f + 0.22f * pulseProgress).dp
        accentBorderColor != null -> 1.25.dp
        else -> 0.95.dp
    }

    // Internal curved-glass refraction sheen + corner chromatic glow + subtle pulse wash
    val glassSheenModifier = Modifier.drawWithCache {
        val topSheen = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.11f else 0.56f),
                Color.White.copy(alpha = if (tokens.isDark) 0.03f else 0.14f),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.42f
        )
        val diagGloss = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (tokens.isDark) 0.065f else 0.28f),
                Color.Transparent,
                tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.05f else 0.04f)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        val wash = accentTintColor?.let {
            Brush.radialGradient(
                colors = listOf(it, Color.Transparent),
                center = Offset(size.width * 0.92f, 0f),
                radius = size.maxDimension * 0.90f
            )
        }
        val pulseWash = if (pulseAccent) {
            Brush.radialGradient(
                colors = listOf(resolvedPulseColor, tertiary.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(size.width * 0.5f, 0f),
                radius = size.maxDimension * 0.98f
            )
        } else null
        onDrawBehind {
            drawRect(brush = topSheen)
            drawRect(brush = diagGloss)
            if (wash != null) {
                drawRect(brush = wash)
            }
            if (pulseWash != null) {
                drawRect(
                    brush = pulseWash,
                    alpha = (if (tokens.isDark) 0.075f else 0.05f) * pulseProgress
                )
            }
            // Crisp specular glass edge line along the top
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (tokens.isDark) 0.34f else 0.85f),
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.12f, 1.dp.toPx()),
                end = Offset(size.width * 0.88f, 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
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
    val tokens = LocalFluidTokens.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.55.dp,
        color = tokens.separatorColor
    )
}

/**
 * Official Apple HIG sheet grabber capsule (36×5pt centered pill using tertiaryLabel).
 */
@Composable
fun IosSheetGrabber(modifier: Modifier = Modifier) {
    val tokens = LocalFluidTokens.current
    Box(
        modifier = modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .width(36.dp)
            .height(5.dp)
            .clip(CircleShape)
            .background(tokens.labelTertiary)
    )
}

/**
 * Official Apple HIG inset-grouped section header (uppercase footnote muted label).
 */
@Composable
fun IosSectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    Text(
        text = text.uppercase(ES_LOCALE),
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
        ),
        color = tokens.labelSecondary,
        modifier = modifier.padding(horizontal = 14.dp, vertical = 4.dp)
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
