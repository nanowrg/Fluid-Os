package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.model.PriorityLevel
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors

@Composable
fun FluidBackdrop(
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    val infiniteTransition = rememberInfiniteTransition(label = "backdrop_anim")
    val sweepProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when (tokens.style) {
            FluidThemeStyle.BRUTALIST -> {
                // Architectural Swiss poster grid + bold diagonal registration marks
                val step = 56.dp.toPx()
                val lineColor = outlineVariant.copy(alpha = if (tokens.isDark) 0.16f else 0.24f)
                var x = step
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    y += step
                }
                // Bold Brutalist corner graphic bar
                drawRect(
                    color = tertiary.copy(alpha = if (tokens.isDark) 0.12f else 0.08f),
                    topLeft = Offset(0f, 0f),
                    size = Size(14.dp.toPx(), size.height)
                )
            }

            FluidThemeStyle.MINIMALIST -> {
                // Soft Apple/Expressive multi-radial ambient atmosphere
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = if (tokens.isDark) 0.16f else 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = if (tokens.isDark) 0.12f else 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.82f),
                        radius = size.maxDimension * 0.5f
                    )
                )
            }

            FluidThemeStyle.CYBERPUNK -> {
                // Animated scanline sweep + neon perspective telemetry grid
                val step = 32.dp.toPx()
                val gridColor = primary.copy(alpha = if (tokens.isDark) 0.11f else 0.09f)
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.8.dp.toPx())
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
                    y += step
                }
                // Moving horizontal laser scanline
                val scanY = size.height * sweepProgress
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primary.copy(alpha = 0.35f),
                            secondary.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, scanY),
                    end = Offset(size.width, scanY),
                    strokeWidth = 2.dp.toPx()
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = if (tokens.isDark) 0.16f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.88f),
                        radius = size.maxDimension * 0.6f
                    )
                )
            }
        }
    }
}

@Composable
fun FluidCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    accentBorderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalFluidTokens.current
    val shape = tokens.cardShape
    val resolvedBorderColor = accentBorderColor ?: tokens.borderColor
    val animBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(tokens.animationDurationMs),
        label = "cardBg"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val styledModifier = modifier
        .then(
            when (tokens.style) {
                FluidThemeStyle.BRUTALIST -> Modifier.drawBehind {
                    val offsetPx = 5.dp.toPx()
                    drawRect(
                        color = tokens.hardShadowColor,
                        topLeft = Offset(offsetPx, offsetPx),
                        size = Size(size.width, size.height)
                    )
                }

                FluidThemeStyle.MINIMALIST -> Modifier

                FluidThemeStyle.CYBERPUNK -> Modifier.drawBehind {
                    val offsetPx = 3.dp.toPx()
                    val cut = 14.dp.toPx()
                    val path = Path().apply {
                        moveTo(cut + offsetPx, offsetPx)
                        lineTo(size.width + offsetPx, offsetPx)
                        lineTo(size.width + offsetPx, size.height - cut + offsetPx)
                        lineTo(size.width - cut + offsetPx, size.height + offsetPx)
                        lineTo(offsetPx, size.height + offsetPx)
                        lineTo(offsetPx, cut + offsetPx)
                        close()
                    }
                    drawPath(path, color = tokens.hardShadowColor)
                }
            }
        )

    val borderStroke = when (tokens.style) {
        FluidThemeStyle.BRUTALIST -> BorderStroke(2.5.dp, resolvedBorderColor)
        FluidThemeStyle.MINIMALIST -> BorderStroke(0.8.dp, resolvedBorderColor)
        FluidThemeStyle.CYBERPUNK -> BorderStroke(
            width = 1.5.dp,
            brush = if (accentBorderColor != null) {
                Brush.linearGradient(listOf(accentBorderColor, secondary))
            } else {
                Brush.linearGradient(listOf(primary.copy(alpha = 0.85f), secondary.copy(alpha = 0.65f)))
            }
        )
    }

    Surface(
        modifier = styledModifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = animBg,
        tonalElevation = if (tokens.style == FluidThemeStyle.MINIMALIST) 2.dp else 0.dp,
        shadowElevation = if (tokens.style == FluidThemeStyle.MINIMALIST) 2.dp else 0.dp,
        border = borderStroke
    ) {
        Box(
            modifier = Modifier.drawWithContent {
                drawContent()
                if (tokens.style == FluidThemeStyle.CYBERPUNK) {
                    // HUD tactical corner bracket accent
                    val bracketLen = 10.dp.toPx()
                    val strokeW = 2.dp.toPx()
                    drawLine(
                        color = primary,
                        start = Offset(size.width - bracketLen - 4.dp.toPx(), 4.dp.toPx()),
                        end = Offset(size.width - 4.dp.toPx(), 4.dp.toPx()),
                        strokeWidth = strokeW
                    )
                    drawLine(
                        color = primary,
                        start = Offset(size.width - 4.dp.toPx(), 4.dp.toPx()),
                        end = Offset(size.width - 4.dp.toPx(), bracketLen + 4.dp.toPx()),
                        strokeWidth = strokeW
                    )
                }
            },
            content = content
        )
    }
}

@Composable
fun FluidSectionDivider(modifier: Modifier = Modifier) {
    val tokens = LocalFluidTokens.current
    when (tokens.style) {
        FluidThemeStyle.BRUTALIST -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 2.5.dp,
                color = tokens.borderColor
            )
        }
        FluidThemeStyle.MINIMALIST -> {
            HorizontalDivider(
                modifier = modifier,
                thickness = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
        FluidThemeStyle.CYBERPUNK -> {
            val primary = MaterialTheme.colorScheme.primary
            val secondary = MaterialTheme.colorScheme.secondary
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(primary, secondary, Color.Transparent)))
            )
        }
    }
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
        tokens.style == FluidThemeStyle.BRUTALIST && tokens.isDark && priority == PriorityLevel.HIGH -> Color(0xFF080808)
        tokens.style == FluidThemeStyle.CYBERPUNK && priority == PriorityLevel.HIGH -> Color(0xFF1A1800)
        tokens.style == FluidThemeStyle.CYBERPUNK && priority == PriorityLevel.MEDIUM -> Color(0xFF04141F)
        else -> Color.White
    }

    val shape = tokens.chipShape
    val label = when (tokens.style) {
        FluidThemeStyle.BRUTALIST -> "[${priority.labelEs.uppercase()} // $score]"
        FluidThemeStyle.MINIMALIST -> "${priority.labelEs} · $score"
        FluidThemeStyle.CYBERPUNK -> "PWR:$score // ${priority.raw}"
    }

    Row(
        modifier = modifier
            .background(badgeColor, shape)
            .border(
                width = if (tokens.style == FluidThemeStyle.BRUTALIST) 1.5.dp else 0.dp,
                color = if (tokens.style == FluidThemeStyle.BRUTALIST) tokens.borderColor else Color.Transparent,
                shape = shape
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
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
            .background(swatch.copy(alpha = if (tokens.isDark) 0.20f else 0.12f), shape)
            .border(
                width = if (tokens.style == FluidThemeStyle.BRUTALIST) 1.5.dp else 1.dp,
                color = if (tokens.style == FluidThemeStyle.BRUTALIST) tokens.borderColor else swatch.copy(alpha = 0.75f),
                shape = shape
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (tokens.style == FluidThemeStyle.BRUTALIST) 8.dp else 7.dp)
                .background(
                    swatch,
                    if (tokens.style == FluidThemeStyle.MINIMALIST) CircleShape else tokens.chipShape
                )
        )
        Text(
            text = if (tokens.uppercaseHeaders) name.ifBlank { "GENERAL" }.uppercase() else name.ifBlank { "General" },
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
    val tokens = LocalFluidTokens.current
    when (tokens.style) {
        FluidThemeStyle.BRUTALIST -> Box(
            modifier = modifier
                .width(6.dp)
                .height(34.dp)
                .background(color)
                .border(1.5.dp, tokens.borderColor)
        )
        FluidThemeStyle.MINIMALIST -> Box(
            modifier = modifier
                .width(4.dp)
                .height(28.dp)
                .clip(CircleShape)
                .background(color)
        )
        FluidThemeStyle.CYBERPUNK -> Box(
            modifier = modifier
                .width(4.dp)
                .height(34.dp)
                .background(
                    Brush.verticalGradient(listOf(color, MaterialTheme.colorScheme.secondary))
                )
        )
    }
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
