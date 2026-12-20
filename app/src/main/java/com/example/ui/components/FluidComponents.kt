package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.model.BioEnergyLevel
import com.example.data.model.PriorityLevel
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val bgColor = MaterialTheme.colorScheme.background
    val basePrimary = MaterialTheme.colorScheme.primary
    val baseTertiary = MaterialTheme.colorScheme.tertiary

    val targetPrimary = when {
        isFocusActive -> basePrimary
        bioEnergyLevel == BioEnergyLevel.HIGH -> basePrimary
        bioEnergyLevel == BioEnergyLevel.LOW -> baseTertiary
        else -> basePrimary
    }
    val targetTertiary = when (bioEnergyLevel) {
        BioEnergyLevel.HIGH -> baseTertiary
        BioEnergyLevel.BALANCED -> baseTertiary
        BioEnergyLevel.LOW -> basePrimary.copy(alpha = 0.7f)
    }
    val animPrimary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 650),
        label = "bioBackdropPrimary"
    )
    val animTertiary by animateColorAsState(
        targetValue = targetTertiary,
        animationSpec = tween(durationMillis = 650),
        label = "bioBackdropTertiary"
    )

    if (tokens.isAmoled) {
        // Pure #000000 black canvas so OLED pixels stay truly off
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
        )
    } else {
        val transition = rememberInfiniteTransition(label = "bioAuraTransition")
        val breathDuration = when {
            isFocusActive -> 3200
            bioEnergyLevel == BioEnergyLevel.HIGH -> 4200
            bioEnergyLevel == BioEnergyLevel.BALANCED -> 6200
            else -> 7800
        }
        val breatheAlpha by transition.animateFloat(
            initialValue = if (isFocusActive) 0.58f else 0.78f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = breathDuration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auraBreathFactor"
        )
        val drift by transition.animateFloat(
            initialValue = -0.04f,
            targetValue = 0.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = breathDuration * 2, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auraDrift"
        )
        val energyScale = when (bioEnergyLevel) {
            BioEnergyLevel.HIGH -> 1.24f
            BioEnergyLevel.BALANCED -> 0.96f // calm, neutral equilibrium
            BioEnergyLevel.LOW -> 0.72f
        }
        val baseSecondary = MaterialTheme.colorScheme.secondary

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(bgColor)
                .drawWithCache {
                    val primaryAlpha = (if (tokens.isDark) 0.16f else 0.105f) * energyScale
                    val tertiaryAlpha = (if (tokens.isDark) 0.125f else 0.08f) * energyScale
                    val balanceAlpha = (if (tokens.isDark) 0.09f else 0.055f) * (if (bioEnergyLevel == BioEnergyLevel.BALANCED) 1.25f else 0.85f)

                    val primaryBrush = Brush.radialGradient(
                        colors = listOf(
                            animPrimary.copy(alpha = primaryAlpha.coerceIn(0.04f, 0.28f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * (0.84f + drift), size.height * (0.10f - drift * 0.6f)),
                        radius = size.maxDimension * 0.58f
                    )
                    val tertiaryBrush = Brush.radialGradient(
                        colors = listOf(
                            animTertiary.copy(alpha = tertiaryAlpha.coerceIn(0.03f, 0.22f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * (0.12f - drift), size.height * (0.82f + drift * 0.5f)),
                        radius = size.maxDimension * 0.54f
                    )
                    val equilibriumBrush = Brush.radialGradient(
                        colors = listOf(
                            baseSecondary.copy(alpha = balanceAlpha.coerceIn(0.025f, 0.16f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.50f, size.height * (0.46f + drift * 0.8f)),
                        radius = size.maxDimension * 0.62f
                    )
                    onDrawBehind {
                        drawRect(brush = equilibriumBrush, alpha = 0.85f + 0.15f * breatheAlpha)
                        drawRect(brush = primaryBrush, alpha = breatheAlpha)
                        drawRect(brush = tertiaryBrush, alpha = breatheAlpha)
                    }
                }
        )
    }
}

@Composable
fun FluidCard(
    modifier: Modifier = Modifier,
    containerColor: Color = if (LocalFluidTokens.current.isAmoled) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surface
    },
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

    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = animBg,
        tonalElevation = if (tokens.isAmoled) 0.dp else 2.dp,
        shadowElevation = if (tokens.isAmoled || tokens.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = if (accentBorderColor != null) 1.5.dp else tokens.borderWidth,
            color = resolvedBorderColor
        )
    ) {
        Box(content = content)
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
                color = swatch.copy(alpha = if (tokens.isAmoled) 0.6f else 0.45f),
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
