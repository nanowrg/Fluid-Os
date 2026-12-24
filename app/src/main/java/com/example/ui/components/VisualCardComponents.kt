package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalFluidTokens

/**
 * Compact tinted pill badge with optional leading icon, used inside Idea and Project cards
 * for quick visual scanning instead of dense dot-separated metadata strings.
 */
@Composable
fun CardMetaChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    containerColor: Color? = null,
    borderColor: Color? = null
) {
    val tokens = LocalFluidTokens.current
    val resolvedBg = containerColor ?: if (tokens.isDark) {
        Color.White.copy(alpha = 0.065f)
    } else {
        tokens.accentSolid.copy(alpha = 0.055f)
    }
    val resolvedBorder = borderColor ?: if (tokens.isDark) {
        Color.White.copy(alpha = 0.09f)
    } else {
        tokens.accentSolid.copy(alpha = 0.08f)
    }
    Row(
        modifier = modifier
            .clip(tokens.chipShape)
            .background(resolvedBg)
            .border(width = 0.75.dp, color = resolvedBorder, shape = tokens.chipShape)
            .padding(horizontal = 8.dp, vertical = 3.5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Thin rounded vertical accent bar on the leading edge of idea cards to give instant
 * priority/project visual identity without cluttering text.
 */
@Composable
fun CardLeadingAccentBar(
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(3.5.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(color, color.copy(alpha = 0.45f))
                )
            )
    )
}

/**
 * Smooth rounded horizontal progress bar for project cards and subtask checklists.
 */
@Composable
fun CardProgressTrack(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    heightDp: Int = 6
) {
    val tokens = LocalFluidTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val trackBg = if (tokens.isDark) {
        Color.White.copy(alpha = 0.09f)
    } else {
        tokens.accentSolid.copy(alpha = 0.08f)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(trackBg)
    ) {
        if (clamped > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accentColor, accentColor.copy(alpha = 0.72f))
                        )
                    )
            )
        }
    }
}

/**
 * Elevated Bento-style metric tile with soft corner radial wash, big KPI value,
 * compact status pill, and circular ring gauge.
 */
@Composable
fun BentoMetricCard(
    label: String,
    value: String,
    badgeText: String,
    progress: Float,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalFluidTokens.current
    val glowBrush = Brush.radialGradient(
        colors = listOf(
            accentColor.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
            accentColor.copy(alpha = if (tokens.isDark) 0.06f else 0.04f),
            Color.Transparent
        )
    )

    FluidCard(
        modifier = modifier,
        accentTintColor = accentColor.copy(alpha = if (tokens.isDark) 0.18f else 0.10f),
        pulseAccent = true,
        pulseColor = accentColor,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(glowBrush)
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = if (tokens.isDark) 0.32f else 0.20f),
                                        accentColor.copy(alpha = if (tokens.isDark) 0.12f else 0.08f)
                                    )
                                )
                            )
                            .border(
                                width = 0.9.dp,
                                color = accentColor.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(9.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (tokens.isDark) Color.White else accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.0).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (tokens.isDark) Color.White else accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                accentColor.copy(alpha = if (tokens.isDark) 0.28f else 0.14f)
                            )
                            .border(
                                width = 0.75.dp,
                                color = accentColor.copy(alpha = 0.42f),
                                shape = CircleShape
                            )
                            .padding(horizontal = 9.dp, vertical = 3.5.dp)
                    )
                    SageCircularProgressRing(
                        progress = progress,
                        size = 34.dp,
                        strokeWidth = 3.8.dp,
                        accentColor = accentColor
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = if (progress > 0.01f) 0.98f else 0.55f))
                        )
                    }
                }
            }
        }
    }
}
