package com.example.ui.screens.dca

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DcaEquityPoint
import com.example.data.model.EquityTimeframe
import com.example.ui.components.PulsingHaloDot
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Concept Hero Vault Card for Fluid Ledger (DCA).
 * Embeds the real-time interactive Equity Curve directly across the card's background glass
 * layer, updating live to match the selected timeframe (LIVE, 1D, 1W, 1M, TODO) with:
 * - Profit/loss reactive breathing aurora glow
 * - Live tick diagonal glass shimmer sweep on every market update
 * - Glowing Bezier background equity line + dashed cost-basis + pulsing radar beacon
 * - Direct touch-to-scrub readout embedded right inside the hero card
 */
@Composable
fun DcaConceptHeroCard(
    totalValueUsd: Double,
    totalCostUsd: Double,
    holdingsCount: Int,
    transactionsCount: Int,
    hasSamples: Boolean,
    isEquityApproximate: Boolean,
    bitgetConfigured: Boolean,
    isSyncingBitget: Boolean,
    simpleFxConfigured: Boolean = false,
    isSyncingSimpleFx: Boolean = false,
    isRefreshingPrices: Boolean,
    lastPriceUpdateMillis: Long,
    equityCurve: List<DcaEquityPoint>,
    timeframe: EquityTimeframe,
    isLoadingEquityCurve: Boolean,
    onSelectTimeframe: (EquityTimeframe) -> Unit,
    onAddTransaction: () -> Unit,
    onToggleLedger: () -> Unit,
    onRefreshPrices: () -> Unit,
    onSyncBitget: () -> Unit,
    onSyncSimpleFx: () -> Unit = {},
    currencyCode: String = "USD",
    fxRate: Double = 1.0,
    modifier: Modifier = Modifier
) {
    val safeRate = if (fxRate > 0.0) fxRate else 1.0
    val displayLocale = remember(currencyCode) {
        when (currencyCode.uppercase()) {
            "EUR" -> Locale.GERMANY
            "MXN" -> Locale.forLanguageTag("es-MX")
            else -> Locale.US
        }
    }
    val usdFmt = remember(currencyCode, displayLocale) {
        NumberFormat.getCurrencyInstance(displayLocale).apply {
            currency = Currency.getInstance(currencyCode.uppercase())
        }
    }
    val compactFmt = remember(currencyCode, displayLocale) {
        NumberFormat.getCurrencyInstance(displayLocale).apply {
            currency = Currency.getInstance(currencyCode.uppercase())
            maximumFractionDigits = 0
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("es-ES")) }

    var scrubIndex by remember(equityCurve, timeframe) { mutableStateOf<Int?>(null) }

    val isResumed by com.example.ui.components.rememberIsAppResumed()
    val animEnabled = com.example.ui.components.rememberAnimationsEnabled()
    val livePulse: Float
    val radarWave: Float
    if (isResumed && animEnabled) {
        val pulseTransition = rememberInfiniteTransition(label = "conceptHeroPulse")
        val p by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(2100, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "conceptHeroPulseVal"
        )
        val r by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(2400, easing = LinearEasing),
                RepeatMode.Restart
            ),
            label = "conceptHeroRadarVal"
        )
        livePulse = p
        radarWave = r
    } else {
        livePulse = 0.5f
        radarWave = 0f
    }

    // Diagonal light shimmer sweeps across the glass whenever a fresh market tick arrives
    val shimmerProgress = remember { Animatable(1.4f) }
    LaunchedEffect(lastPriceUpdateMillis) {
        if (lastPriceUpdateMillis > 0L) {
            shimmerProgress.snapTo(-0.4f)
            shimmerProgress.animateTo(1.4f, animationSpec = tween(1050, easing = FastOutSlowInEasing))
        }
    }

    val activePt = scrubIndex?.let { equityCurve.getOrNull(it) }
    val firstPt = equityCurve.firstOrNull()

    val displayEquity = activePt?.equityUsd ?: totalValueUsd
    val displayCost = activePt?.costBasisUsd ?: totalCostUsd
    val refBase = when {
        displayCost > 0.0 -> displayCost
        firstPt != null && firstPt.equityUsd > 0.0 -> firstPt.equityUsd
        else -> 0.0
    }
    val deltaUsd = if (displayCost > 0.0) displayEquity - displayCost else (displayEquity - refBase)
    val deltaPct = if (refBase > 0.0) (deltaUsd / refBase) * 100.0 else 0.0
    val isProfit = deltaUsd >= 0.0

    val profitGreen = Color(0xFF22E58B)
    val lossCoral = Color(0xFFFF5A79)
    val violetCore = Color(0xFF6D28D9)
    val indigoCore = Color(0xFF3730A3)
    val obsidianDeep = Color(0xFF0E091B)
    val magentaGlow = Color(0xFFD946EF)
    val costLineLavender = Color(0xFFC4B5FD)

    val trendAccent by animateColorAsState(
        targetValue = if (isProfit) profitGreen else lossCoral,
        animationSpec = tween(420),
        label = "conceptHeroTrendColor"
    )

    val maxVal = remember(equityCurve) {
        equityCurve.maxOfOrNull { maxOf(it.equityUsd, it.costBasisUsd) } ?: 0.0
    }
    val minVal = remember(equityCurve) {
        equityCurve.minOfOrNull { pt ->
            if (pt.costBasisUsd > 0.0) minOf(pt.equityUsd, pt.costBasisUsd) else pt.equityUsd
        } ?: 0.0
    }

    val cornerShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cornerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF2E1065), indigoCore, obsidianDeep),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 1200f)
                )
            )
            .border(
                width = (1.0f + 0.55f * livePulse).dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f + 0.16f * livePulse),
                        trendAccent.copy(alpha = 0.52f),
                        magentaGlow.copy(alpha = 0.36f)
                    )
                ),
                shape = cornerShape
            )
            .testTag("dca_concept_hero_card")
    ) {
        // LAYER 1: Ambient breathing auroras + diagonal tick shimmer + full-bleed background equity curve
        Canvas(modifier = Modifier.matchParentSize()) {
            // Top-right violet/magenta depth aurora
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(violetCore.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.12f),
                    radius = size.width * 0.8f
                )
            )
            // Reactive profit/loss bottom-right aurora
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        trendAccent.copy(alpha = 0.16f + 0.10f * livePulse),
                        magentaGlow.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.58f),
                    radius = size.width * 0.82f
                )
            )
            // Diagonal live tick shimmer sweep
            val sx = shimmerProgress.value
            if (sx in -0.39f..1.39f) {
                val bandW = size.width * 0.32f
                val startX = sx * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.09f),
                            trendAccent.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        start = Offset(startX - bandW, 0f),
                        end = Offset(startX + bandW, size.height * 0.75f)
                    )
                )
            }

            // Full-bleed background equity curve spanning lower ~62% of the card
            if (equityCurve.size >= 2) {
                val maxV = equityCurve.maxOf { maxOf(it.equityUsd, it.costBasisUsd) }
                val minV = equityCurve.minOf { pt ->
                    if (pt.costBasisUsd > 0.0) minOf(pt.equityUsd, pt.costBasisUsd) else pt.equityUsd
                }
                val span = (maxV - minV).takeIf { it > 0.0 } ?: (maxV * 0.025).coerceAtLeast(1.0)
                val curveTop = size.height * 0.28f
                val curveBottom = size.height * 0.82f
                val curveH = (curveBottom - curveTop).coerceAtLeast(40f)
                val padRight = 14.dp.toPx()
                val curveW = (size.width - padRight).coerceAtLeast(40f)
                val stepX = curveW / (equityCurve.size - 1).toFloat()

                fun yFor(v: Double): Float {
                    val norm = ((v - minV) / span).toFloat().coerceIn(0f, 1f)
                    return curveTop + (1f - norm) * curveH
                }

                // Subtle glass horizontal grid lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = curveTop + frac * curveH
                    drawLine(
                        color = Color.White.copy(alpha = 0.055f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.9.dp.toPx()
                    )
                }

                // Dashed invested cost basis baseline
                if (equityCurve.any { it.costBasisUsd > 0.0 }) {
                    val costPath = Path().apply {
                        moveTo(0f, yFor(equityCurve.first().costBasisUsd))
                        for (i in 1 until equityCurve.size) {
                            lineTo(i * stepX, yFor(equityCurve[i].costBasisUsd))
                        }
                    }
                    drawPath(
                        path = costPath,
                        color = costLineLavender.copy(alpha = 0.42f),
                        style = Stroke(
                            width = 1.25.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }

                // Smooth cubic Bezier equity curve
                val coords = equityCurve.mapIndexed { idx, pt ->
                    Offset(idx * stepX, yFor(pt.equityUsd))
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

                // Soft luminous area fill blending to obsidian bottom
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            trendAccent.copy(alpha = 0.28f),
                            trendAccent.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        startY = curveTop,
                        endY = size.height
                    )
                )

                // Wide outer neon bloom stroke
                drawPath(
                    path = linePath,
                    color = trendAccent.copy(alpha = 0.18f + 0.14f * livePulse),
                    style = Stroke(
                        width = 8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                // Crisp glowing core line
                drawPath(
                    path = linePath,
                    color = trendAccent.copy(alpha = 0.88f),
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Crosshair + live radar beacon
                val activeIdx = (scrubIndex ?: coords.lastIndex).coerceIn(0, coords.lastIndex)
                val activeCenter = coords[activeIdx]

                if (scrubIndex != null) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(activeCenter.x, curveTop * 0.85f),
                        end = Offset(activeCenter.x, curveBottom + 12.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                } else {
                    // Expanding radar ring on live trailing point
                    drawCircle(
                        color = trendAccent.copy(alpha = (1f - radarWave) * 0.42f),
                        radius = (6f + 22f * radarWave).dp.toPx(),
                        center = activeCenter,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                drawCircle(
                    color = trendAccent.copy(alpha = 0.34f + 0.18f * livePulse),
                    radius = 10.dp.toPx(),
                    center = activeCenter
                )
                drawCircle(
                    color = trendAccent,
                    radius = 4.8.dp.toPx(),
                    center = activeCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.0.dp.toPx(),
                    center = activeCenter
                )
            }

            // Gentle top vignette scrim so hero numbers stay super sharp over the glowing curve
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF190C34).copy(alpha = 0.46f),
                        Color(0xFF190C34).copy(alpha = 0.12f),
                        Color.Transparent,
                        obsidianDeep.copy(alpha = 0.54f)
                    )
                )
            )
        }

        // LAYER 2: Interactive foreground vault content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar: brand dot + badges + live clock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PulsingHaloDot(
                        color = if (timeframe == EquityTimeframe.LIVE) trendAccent else Color(0xFFA78BFA),
                        dotSize = 6.dp,
                        haloSize = 14.dp,
                        durationMillis = 1500
                    )
                    Text(
                        text = "FLUID LEDGER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.90f),
                        letterSpacing = 1.sp
                    )
                    if (bitgetConfigured) {
                        StatusChip(label = "BITGET", bg = profitGreen.copy(alpha = 0.22f), fg = profitGreen)
                    }
                    if (simpleFxConfigured) {
                        StatusChip(label = "SIMPLEFX", bg = Color(0xFF38BDF8).copy(alpha = 0.22f), fg = Color(0xFF7DD3FC))
                    }
                    if (hasSamples) {
                        StatusChip(label = "DEMO", bg = Color.White.copy(alpha = 0.16f), fg = Color.White)
                    }
                    if (isEquityApproximate) {
                        StatusChip(label = "~ APROX", bg = Color(0xFFF59E0B).copy(alpha = 0.24f), fg = Color(0xFFFDE68A))
                    }
                }
                Text(
                    text = when {
                        scrubIndex != null && activePt != null -> dateFmt.format(Date(activePt.timestampMillis))
                        timeframe == EquityTimeframe.LIVE && lastPriceUpdateMillis > 0L -> timeFmt.format(Date(lastPriceUpdateMillis))
                        else -> timeframe.label
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (scrubIndex != null) Color.White else Color.White.copy(alpha = 0.70f)
                )
            }

            // Main Hero Balance Readout
            AnimatedContent(
                targetState = usdFmt.format(displayEquity * safeRate),
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically { if (isProfit) it / 4 else -it / 4 }) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically { if (isProfit) -it / 4 else it / 4 })
                },
                label = "dcaConceptBalanceAnim"
            ) { formatted ->
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.2).sp
                    ),
                    color = Color.White
                )
            }

            // P&L Pill + compact Cost / Holdings inline summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(trendAccent.copy(alpha = 0.20f))
                        .border(0.9.dp, trendAccent.copy(alpha = 0.62f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isProfit) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                            contentDescription = null,
                            tint = trendAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${if (isProfit) "+" else ""}${usdFmt.format(deltaUsd * safeRate)} (${String.format(Locale.US, "%.2f%%", deltaPct)})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = "$holdingsCount monedas · $transactionsCount movs",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    fontWeight = FontWeight.Medium
                )
            }

            // Open interactive curve scrubbing window — lets background equity curve breathe & shine
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .pointerInput(equityCurve) {
                        detectTapGestures(
                            onPress = { offset ->
                                if (equityCurve.size >= 2 && size.width > 0) {
                                    val idx = ((offset.x / size.width.toFloat()) * (equityCurve.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, equityCurve.lastIndex)
                                    scrubIndex = idx
                                    tryAwaitRelease()
                                    scrubIndex = null
                                }
                            }
                        )
                    }
                    .pointerInput(equityCurve) {
                        detectHorizontalDragGestures(
                            onDragEnd = { scrubIndex = null },
                            onDragCancel = { scrubIndex = null },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                if (equityCurve.size >= 2 && size.width > 0) {
                                    val idx = ((change.position.x / size.width.toFloat()) * (equityCurve.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, equityCurve.lastIndex)
                                    scrubIndex = idx
                                }
                            }
                        )
                    }
                    .testTag("dca_equity_scrub_area")
            ) {
                if (isLoadingEquityCurve && equityCurve.size < 2) {
                    CircularProgressIndicator(
                        color = Color.White.copy(alpha = 0.85f),
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.Center)
                    )
                } else if (equityCurve.size >= 2) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = compactFmt.format(maxVal * safeRate),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.50f)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = compactFmt.format(minVal * safeRate),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.50f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.28f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (scrubIndex != null) "Soltar para en vivo" else "Desliza sobre la curva",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                } else {
                    Text(
                        text = "Esperando lecturas en vivo…",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            // Glass strip: Invertido vs Curva base legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.26f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(2.dp)
                            .background(costLineLavender.copy(alpha = 0.75f), RoundedCornerShape(50))
                    )
                    Text(
                        text = "Invertido: ${usdFmt.format(displayCost * safeRate)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Text(
                    text = if (timeframe == EquityTimeframe.LIVE) "${equityCurve.size} ticks LIVE" else timeframe.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = costLineLavender.copy(alpha = 0.90f),
                    fontWeight = FontWeight.Bold
                )
            }

            // Timeframe glass pills with accessible 48.dp touch target
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EquityTimeframe.entries.forEach { tf ->
                    val active = tf == timeframe
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    scrubIndex = null
                                    onSelectTimeframe(tf)
                                }
                            )
                            .testTag("dca_equity_tf_${tf.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) Color.White.copy(alpha = 0.24f)
                                    else Color.Black.copy(alpha = 0.18f)
                                )
                                .border(
                                    width = if (active) 1.dp else 0.6.dp,
                                    color = if (active) trendAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(50)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            // Bank-style circular quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                VaultCircleAction(
                    icon = Icons.Outlined.Add,
                    label = "Registrar",
                    onClick = onAddTransaction,
                    testTag = "dca_add_tx_button"
                )
                VaultCircleAction(
                    icon = Icons.Outlined.ReceiptLong,
                    label = "Movs",
                    onClick = onToggleLedger,
                    testTag = "dca_toggle_ledger_button"
                )
                VaultCircleAction(
                    icon = Icons.Outlined.Refresh,
                    label = if (isRefreshingPrices) "Live..." else "Actualizar",
                    isBusy = isRefreshingPrices,
                    onClick = onRefreshPrices,
                    testTag = "dca_refresh_button"
                )
                if (bitgetConfigured) {
                    VaultCircleAction(
                        icon = Icons.Outlined.Sync,
                        label = if (isSyncingBitget) "Sync..." else "Bitget",
                        isBusy = isSyncingBitget,
                        onClick = onSyncBitget,
                        testTag = "dca_sync_bitget_button"
                    )
                }
                if (simpleFxConfigured) {
                    VaultCircleAction(
                        icon = Icons.Outlined.Sync,
                        label = if (isSyncingSimpleFx) "Sync..." else "SimpleFX",
                        isBusy = isSyncingSimpleFx,
                        onClick = onSyncSimpleFx,
                        testTag = "dca_sync_simplefx_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
private fun VaultCircleAction(
    icon: ImageVector,
    label: String,
    isBusy: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(0.9.dp, Color.White.copy(alpha = 0.24f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f),
            fontWeight = FontWeight.Medium
        )
    }
}
