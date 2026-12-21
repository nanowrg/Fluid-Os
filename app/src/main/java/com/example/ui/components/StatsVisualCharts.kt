package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalFluidTokens

data class DonutSegment(
    val label: String,
    val value: Float,
    val color: Color,
    val valueText: String = value.toInt().toString()
)

@Composable
fun StatsDonutChart(
    segments: List<DonutSegment>,
    centerValue: String,
    centerLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    strokeWidth: Dp = 13.dp
) {
    val tokens = LocalFluidTokens.current
    val total = remember(segments) { segments.sumOf { it.value.toDouble() }.toFloat() }
    val trackColor = if (tokens.isDark) Color.White.copy(alpha = 0.09f) else tokens.accentSolid.copy(alpha = 0.08f)
    val sweepScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "donutSweep"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2f
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Base frosted track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (total > 0f) {
                val activeSegments = segments.filter { it.value > 0f }
                val gapDeg = if (activeSegments.size > 1) 4f else 0f
                var startAngle = -90f
                activeSegments.forEach { seg ->
                    val rawSweep = (seg.value / total) * 360f * sweepScale
                    val drawSweep = (rawSweep - gapDeg).coerceAtLeast(1.5f)
                    drawArc(
                        color = seg.color,
                        startAngle = startAngle + gapDeg / 2f,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    startAngle += rawSweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatsLegendList(
    segments: List<DonutSegment>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        segments.forEach { seg ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(seg.color)
                    )
                    Text(
                        text = seg.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = seg.valueText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Smooth iOS-inspired area sparkline chart matching the reference curved heart-rate graph.
 */
@Composable
fun StatsSmoothAreaChart(
    values: List<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp
) {
    val tokens = LocalFluidTokens.current
    val fillTop = accentColor.copy(alpha = if (tokens.isDark) 0.38f else 0.24f)
    val fillBottom = accentColor.copy(alpha = 0.02f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        if (values.isEmpty()) return@Canvas
        val pts = if (values.size == 1) listOf(values.first(), values.first()) else values
        val maxV = (pts.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val w = size.width
        val h = size.height
        val topPad = 8.dp.toPx()
        val usableH = (h - topPad - 4.dp.toPx()).coerceAtLeast(8f)
        val stepX = w / (pts.size - 1).coerceAtLeast(1)

        val coords = pts.mapIndexed { idx, v ->
            val norm = (v / maxV).coerceIn(0f, 1f)
            Offset(idx * stepX, topPad + usableH * (1f - norm))
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val areaPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }

        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(colors = listOf(fillTop, fillBottom))
        )
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Highlight peak dot
        val peakIdx = pts.indices.maxByOrNull { pts[it] } ?: pts.lastIndex
        val peakPt = coords[peakIdx]
        drawCircle(color = accentColor.copy(alpha = 0.25f), radius = 6.dp.toPx(), center = peakPt)
        drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = peakPt)
        drawCircle(color = accentColor, radius = 1.9.dp.toPx(), center = peakPt)
    }
}

/**
 * Semicircular biometric gauge arc used as the hero Flow Score readout inside Bioneural.
 */
@Composable
fun StatsGaugeArc(
    scorePercent: Int,
    statusLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 118.dp
) {
    val tokens = LocalFluidTokens.current
    val clamped = scorePercent.coerceIn(0, 100) / 100f
    val animProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "gaugeArcProgress"
    )
    val trackColor = if (tokens.isDark) Color.White.copy(alpha = 0.10f) else tokens.accentSolid.copy(alpha = 0.09f)

    Box(
        modifier = modifier.size(width = size, height = size * 0.80f),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 11.dp.toPx()
            val arcDiameter = minOf(this.size.width, this.size.height * 1.32f) - strokePx - 4f
            val left = (this.size.width - arcDiameter) / 2f
            val top = strokePx / 2f + 6f
            val arcSize = Size(arcDiameter, arcDiameter)

            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            drawArc(
                color = accentColor,
                startAngle = 150f,
                sweepAngle = (240f * animProgress).coerceAtLeast(4f),
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Text(
                text = "$scorePercent%",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                color = accentColor
            )
        }
    }
}

/**
 * Compact 28-day (4 weeks x 7 days) contribution heatmap for instant consistency readout.
 */
@Composable
fun StatsActivityHeatmap(
    countsLast28Days: List<Int>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val maxCount = remember(countsLast28Days) { (countsLast28Days.maxOrNull() ?: 1).coerceAtLeast(1) }
    val emptyCell = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else tokens.accentSolid.copy(alpha = 0.07f)
    val padded = remember(countsLast28Days) {
        if (countsLast28Days.size >= 28) countsLast28Days.takeLast(28)
        else List(28 - countsLast28Days.size) { 0 } + countsLast28Days
    }
    val rows = remember(padded) { padded.chunked(7) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        rows.forEachIndexed { rowIdx, week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                week.forEachIndexed { colIdx, count ->
                    val isTodayCell = rowIdx == rows.lastIndex && colIdx == week.lastIndex
                    val intensity = if (count <= 0) 0f else (0.28f + 0.72f * (count.toFloat() / maxCount.toFloat())).coerceIn(0.28f, 1f)
                    val cellColor = if (count <= 0) emptyCell else accentColor.copy(alpha = intensity)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(cellColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isTodayCell) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (count > 0) tokens.onAccentSolid else accentColor)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "28 días",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(0f, 0.35f, 0.65f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (alpha == 0f) emptyCell else accentColor.copy(alpha = alpha))
                    )
                }
                Text(
                    text = "+",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Compact dual-bar ratio strip for project or ecosystem split with rounded ends.
 */
@Composable
fun StatsCapsuleMeter(
    ratio: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 9.dp
) {
    val tokens = LocalFluidTokens.current
    val track = if (tokens.isDark) Color.White.copy(alpha = 0.10f) else tokens.accentSolid.copy(alpha = 0.08f)
    val animRatio by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "capsuleMeter"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = track, size = size, cornerRadius = r)
        if (animRatio > 0.01f) {
            val fillW = (size.width * animRatio).coerceAtLeast(size.height)
            drawRoundRect(
                color = color,
                size = Size(fillW, size.height),
                cornerRadius = r
            )
        }
    }
}
