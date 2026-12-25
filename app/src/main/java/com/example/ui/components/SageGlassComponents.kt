package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFluidTokens

@Composable
fun SageGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color? = null,
    borderColor: Color? = null,
    testTag: String? = null
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sageCircleScale"
    )
    val resolvedBg = containerColor ?: if (tokens.isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }
    val resolvedBorderBrush = if (borderColor != null) {
        Brush.linearGradient(listOf(borderColor, borderColor.copy(alpha = 0.45f)))
    } else {
        Brush.linearGradient(
            colors = if (tokens.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.36f),
                    tokens.accentSolid.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.10f)
                )
            } else {
                listOf(
                    Color.White,
                    tokens.accentSolid.copy(alpha = 0.20f)
                )
            }
        )
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .size(visualSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        resolvedBg,
                        resolvedBg.copy(alpha = if (tokens.isDark) 0.42f else 0.62f)
                    )
                )
            )
            .border(width = 1.dp, brush = resolvedBorderBrush, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SagePillSegmentRow(
    items: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String? = null
) {
    if (items.isEmpty()) return
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val pillShape = remember { RoundedCornerShape(50) }
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val trackPadding = 3.dp

    // Authentic iOS 26 UISegmentedControl: unified translucent pill track + single sliding spring thumb
    val trackBg = remember(tokens.isDark, tokens.fillTertiary) {
        if (tokens.isDark) tokens.fillTertiary else tokens.fillTertiary
    }
    val trackBorder = remember(tokens.isDark, tokens.accentSolid) {
        if (tokens.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.05f)
    }
    val thumbBg = remember(tokens.isDark, tokens.accentSolid) {
        if (tokens.isDark) Color(0xFF3A3A3C).copy(alpha = 0.94f) else Color.White
    }
    val thumbBorder = remember(tokens.isDark) {
        if (tokens.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.06f)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(pillShape)
            .background(trackBg)
            .border(width = 0.65.dp, color = trackBorder, shape = pillShape)
            .padding(trackPadding)
    ) {
        val segmentWidth = maxWidth / items.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "iosSegmentThumbOffset"
        )

        // Elevated sliding glass capsule thumb
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .height(42.dp)
                .shadow(
                    elevation = if (tokens.isDark) 4.dp else 3.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.14f)
                )
                .clip(pillShape)
                .background(thumbBg)
                .border(width = 0.6.dp, color = thumbBorder, shape = pillShape)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, (label, icon) ->
                val selected = index == safeIndex
                val fg by animateColorAsState(
                    targetValue = if (selected) {
                        tokens.labelPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "pillSegFg_$index"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(pillShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                        }
                        .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_$index") else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) tokens.accentSolid else fg,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SageCircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    strokeWidth: Dp = 4.5.dp,
    accentColor: Color = LocalFluidTokens.current.ringAccentWarm,
    trackColor: Color = if (LocalFluidTokens.current.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        LocalFluidTokens.current.accentSolid.copy(alpha = 0.09f)
    },
    centerContent: (@Composable () -> Unit)? = null
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 480),
        label = "sageRingProgress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0.005f) {
                val glowBrush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.65f),
                        accentColor,
                        Color.White.copy(alpha = 0.88f),
                        accentColor
                    )
                )
                drawArc(
                    color = accentColor.copy(alpha = 0.24f),
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = glowBrush,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent?.invoke()
    }
}

@Composable
fun SagePillRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: Color? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null && checked == null,
    testTag: String? = null
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val pillShape = remember { RoundedCornerShape(50) }
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surfaceMid = MaterialTheme.colorScheme.surfaceContainer
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val bgBrush = remember(tokens.isDark, surfaceHigh, surfaceMid, surfaceLow) {
        if (tokens.isDark) {
            Brush.linearGradient(
                listOf(
                    surfaceHigh.copy(alpha = 0.70f),
                    surfaceMid.copy(alpha = 0.64f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.84f),
                    surfaceLow.copy(alpha = 0.68f)
                )
            )
        }
    }
    val borderBrush = remember(tokens.isDark, tokens.glassBorderTop, tokens.glassBorderBottom) {
        Brush.linearGradient(
            listOf(
                tokens.glassBorderTop,
                if (tokens.isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.36f),
                tokens.glassBorderBottom
            )
        )
    }
    val clickAction: (() -> Unit)? = when {
        onClick != null -> { { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() } }
        checked != null && onCheckedChange != null -> {
            {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
        }
        else -> null
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .heightIn(min = 56.dp)
            .clip(pillShape)
            .background(bgBrush)
            .border(width = 0.85.dp, brush = borderBrush, shape = pillShape)
            .then(
                if (clickAction != null) Modifier.clickable(onClick = clickAction) else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (tokens.isDark) Color.White.copy(alpha = 0.10f)
                    else tokens.accentSolid.copy(alpha = 0.065f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!badgeText.isNullOrBlank()) {
            val pillBg = (badgeColor ?: tokens.accentSolid).copy(alpha = if (tokens.isDark) 0.28f else 0.14f)
            val pillFg = badgeColor ?: MaterialTheme.colorScheme.onSurface
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = pillFg,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillBg)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        if (checked != null && onCheckedChange != null) {
            // Classic Apple UISwitch styling (iOS systemGreen when ON, soft fillSecondary when OFF)
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = tokens.switchActiveColor,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = tokens.fillSecondary,
                    uncheckedBorderColor = Color.Transparent,
                    checkedBorderColor = Color.Transparent
                )
            )
        } else if (showChevron) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = tokens.labelTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SageMiniStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null
) {
    val tokens = LocalFluidTokens.current
    val boxShape = remember { RoundedCornerShape(18.dp) }
    val bgColor = if (tokens.isDark) {
        Color.White.copy(alpha = 0.07f)
    } else {
        tokens.accentSolid.copy(alpha = 0.045f)
    }
    Column(
        modifier = modifier
            .clip(boxShape)
            .background(bgColor)
            .border(
                width = 0.75.dp,
                color = if (tokens.isDark) Color.White.copy(alpha = 0.10f) else tokens.accentSolid.copy(alpha = 0.09f),
                shape = boxShape
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (!unit.isNullOrBlank()) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

data class SageChartDay(
    val label: String,
    val value: Int,
    val isHighlighted: Boolean
)

@Composable
fun SageCapsuleBarChart(
    days: List<SageChartDay>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 152.dp
) {
    val tokens = LocalFluidTokens.current
    val maxVal = remember(days) { (days.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1) }
    val activeBarColor = tokens.accentSolid
    val activeBarTertiary = MaterialTheme.colorScheme.tertiary
    val inactiveBarTop = if (tokens.isDark) Color.White.copy(alpha = 0.28f) else tokens.accentSolid.copy(alpha = 0.22f)
    val inactiveBarBottom = if (tokens.isDark) Color.White.copy(alpha = 0.06f) else tokens.accentSolid.copy(alpha = 0.05f)
    val trackColor = if (tokens.isDark) Color.White.copy(alpha = 0.06f) else tokens.accentSolid.copy(alpha = 0.05f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { day ->
                val targetFraction = (day.value.toFloat() / maxVal.toFloat()).coerceIn(0.14f, 1f)
                val barFraction by animateFloatAsState(
                    targetValue = if (day.value == 0) 0.14f else targetFraction,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "barFrac_${day.label}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barWidth = (size.width * 0.82f).coerceAtLeast(12f)
                        val xOffset = (size.width - barWidth) / 2f
                        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        // Subtle glass capsule rail
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(xOffset, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = radius
                        )
                        val barH = (size.height * barFraction).coerceAtLeast(barWidth * 0.72f)
                        val topY = size.height - barH
                        if (day.isHighlighted) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(activeBarColor, activeBarTertiary.copy(alpha = 0.85f)),
                                    startY = topY,
                                    endY = size.height
                                ),
                                topLeft = Offset(xOffset, topY),
                                size = Size(barWidth, barH),
                                cornerRadius = radius
                            )
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                                    startY = topY,
                                    endY = topY + barH * 0.35f
                                ),
                                topLeft = Offset(xOffset, topY),
                                size = Size(barWidth, barH),
                                cornerRadius = radius
                            )
                        } else {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(inactiveBarTop, inactiveBarBottom),
                                    startY = topY,
                                    endY = size.height
                                ),
                                topLeft = Offset(xOffset, topY),
                                size = Size(barWidth, barH),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEach { day ->
                Text(
                    text = day.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (day.isHighlighted) FontWeight.Bold else FontWeight.Normal,
                    color = if (day.isHighlighted) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
