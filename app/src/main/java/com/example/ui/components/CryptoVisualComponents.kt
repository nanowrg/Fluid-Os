package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CryptoChartPoint
import kotlin.math.roundToInt

fun parseHexColor(hex: String, fallback: Color = Color(0xFFF7931A)): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex.trim()))
}.getOrDefault(fallback)

/**
 * Distinct crypto coin emblem badge with brand color background and crisp symbol glyph.
 */
@Composable
fun CryptoCoinBadge(
    symbol: String,
    brandColor: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val upper = symbol.trim().uppercase()
    val glyph = when (upper) {
        "BTC" -> "₿"
        "ETH" -> "Ξ"
        "SOL" -> "◎"
        "USDC", "USDT" -> "$"
        "BNB" -> "◆"
        "XRP" -> "✕"
        "ADA" -> "₳"
        else -> upper.take(3)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        brandColor.copy(alpha = 0.28f),
                        brandColor.copy(alpha = 0.14f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = brandColor.copy(alpha = 0.42f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            color = brandColor,
            fontWeight = FontWeight.Bold,
            fontSize = when {
                glyph.length == 1 -> (size.value * 0.44f).sp
                glyph.length == 2 -> (size.value * 0.30f).sp
                else -> (size.value * 0.24f).sp
            }
        )
    }
}

/**
 * Smooth interactive Bezier crypto line chart inspired by the attached DCA wallet reference:
 * glowing terminal dot, subtle vertical gradient fill, and touch-to-scrub price preview.
 */
@Composable
fun CryptoLineChart(
    points: List<CryptoChartPoint>,
    lineColor: Color,
    onScrubPoint: (CryptoChartPoint?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var scrubIndex by remember(points) { mutableStateOf<Int?>(null) }

    Box(
        modifier = modifier
            .pointerInput(points) {
                detectTapGestures(
                    onPress = { offset ->
                        if (points.size >= 2 && size.width > 0) {
                            val idx = ((offset.x / size.width.toFloat()) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            scrubIndex = idx
                            onScrubPoint(points[idx])
                            tryAwaitRelease()
                            scrubIndex = null
                            onScrubPoint(null)
                        }
                    }
                )
            }
            .pointerInput(points) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scrubIndex = null
                        onScrubPoint(null)
                    },
                    onDragCancel = {
                        scrubIndex = null
                        onScrubPoint(null)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (points.size >= 2 && size.width > 0) {
                            val idx = ((change.position.x / size.width.toFloat()) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            scrubIndex = idx
                            onScrubPoint(points[idx])
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (points.size < 2) return@Canvas
            val minP = points.minOf { it.priceUsd }
            val maxP = points.maxOf { it.priceUsd }
            val range = (maxP - minP).takeIf { it > 0.0 } ?: (maxP * 0.01).coerceAtLeast(0.01)

            val padTop = 18.dp.toPx()
            val padBottom = 18.dp.toPx()
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(10f)
            val stepX = size.width / (points.size - 1).toFloat()

            val coords = points.mapIndexed { i, pt ->
                val x = i * stepX
                val normalized = ((pt.priceUsd - minP) / range).toFloat()
                val y = padTop + (1f - normalized) * chartH
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, size.height)
                lineTo(coords.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.28f),
                        lineColor.copy(alpha = 0.06f),
                        Color.Transparent
                    )
                )
            )

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Active scrubbed point or terminal glowing dot
            val dotIdx = scrubIndex ?: coords.lastIndex
            val dotCenter = coords[dotIdx]

            if (scrubIndex != null) {
                drawLine(
                    color = lineColor.copy(alpha = 0.45f),
                    start = Offset(dotCenter.x, 0f),
                    end = Offset(dotCenter.x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            drawCircle(
                color = lineColor.copy(alpha = 0.28f),
                radius = 12.dp.toPx(),
                center = dotCenter
            )
            drawCircle(
                color = lineColor,
                radius = 5.5.dp.toPx(),
                center = dotCenter
            )
            drawCircle(
                color = Color.White,
                radius = 2.2.dp.toPx(),
                center = dotCenter
            )
        }
    }
}
