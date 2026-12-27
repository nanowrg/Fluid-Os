package com.example.ui.screens.dca

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.ui.components.CryptoCoinBadge
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.PulsingHaloDot
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Distinct bank/Ledger fintech experience for Spot DCA tracking.
 * Features rich pulsing purple/obsidian gradients, live animated quote polling,
 * multi-exchange manual purchase history, and auto-recomputed average buy price.
 * Achievements/goals and API settings are intentionally omitted (Bitget API lives in global Settings).
 */
@Composable
fun DcaScreen(
    holdings: List<DcaHolding>,
    transactions: List<DcaTransaction>,
    liveQuotes: Map<String, CryptoMarketQuote>,
    priceTickDirection: Map<String, Int>,
    lastPriceUpdateMillis: Long,
    isRefreshingPrices: Boolean,
    selectedAssetChart: List<CryptoChartPoint>,
    isLoadingChart: Boolean,
    onEnsureSamples: () -> Unit,
    onRefreshPrices: (silent: Boolean) -> Unit,
    onLoadAssetChart: (DcaHolding, CryptoTimeframe) -> Unit,
    onSaveTransaction: (existingId: String?, symbol: String, name: String, exchange: String, qty: Double, priceUsd: Double, feeUsd: Double, tsMillis: Long) -> Unit,
    onDeleteTransaction: (DcaTransaction) -> Unit,
    onDeleteHolding: (DcaHolding) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val contentPadding = LocalFluidContentPadding.current

    val usdFmt = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedHolding by remember { mutableStateOf<DcaHolding?>(null) }
    var showAddTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<DcaTransaction?>(null) }
    var prefillSymbolForTx by remember { mutableStateOf("BTC") }
    var showAllTransactions by remember { mutableStateOf(false) }

    // Seed sample ledger once if empty, and poll live prices every 18s while screen is visible
    LaunchedEffect(Unit) {
        onEnsureSamples()
        onRefreshPrices(false)
        while (true) {
            delay(18_000L)
            onRefreshPrices(true)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "dcaLedgerPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dcaLedgerPulseVal"
    )

    val filteredHoldings = remember(holdings, searchQuery) {
        val q = searchQuery.trim().lowercase()
        holdings
            .filter { q.isEmpty() || it.symbol.lowercase().contains(q) || it.name.lowercase().contains(q) }
            .sortedByDescending { h -> h.quantity * (liveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd) }
    }

    val totalValueUsd = remember(holdings, liveQuotes) {
        holdings.sumOf { h -> h.quantity * (liveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd) }
    }
    val totalCostUsd = remember(holdings) {
        holdings.sumOf { h -> h.quantity * h.avgBuyPriceUsd }
    }
    val totalPnlUsd = totalValueUsd - totalCostUsd
    val totalPnlPct = if (totalCostUsd > 0.0) (totalPnlUsd / totalCostUsd) * 100.0 else 0.0
    val isUp = totalPnlUsd >= 0.0
    val gainGreen = Color(0xFF22C55E)
    val lossRed = Color(0xFFEF4444)
    val pnlAccent by animateColorAsState(if (isUp) gainGreen else lossRed, tween(450), label = "dcaPnlColor")

    val hasSamples = remember(holdings, transactions) {
        holdings.any { it.isSampleData } || transactions.any { it.isSampleData }
    }

    val sortedTransactions = remember(transactions) {
        transactions.sortedByDescending { it.timestampMillis }
    }

    // Distinct full-screen bank/ledger gradient tint inspired by the attached purple wallet reference
    val heroPurple = Color(0xFF7C3AED)
    val heroIndigo = Color(0xFF4F46E5)
    val heroMagenta = Color(0xFFEC4899)
    val cardDarkBg = if (tokens.isDark) Color(0xFF14111F) else Color(0xFF1B1530)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (tokens.isDark) {
                        listOf(
                            Color(0xFF2A145A).copy(alpha = 0.85f),
                            Color(0xFF0D0A16),
                            Color(0xFF08070C)
                        )
                    } else {
                        listOf(
                            Color(0xFFEDE9FE),
                            Color(0xFFF5F3FF),
                            Color(0xFFFAF9FF)
                        )
                    }
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Ledger Vault Card (distinct bank-like look with pulsing aura)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(heroPurple, heroIndigo, cardDarkBg)
                            )
                        )
                        .drawWithCache {
                            val aura = Brush.radialGradient(
                                colors = listOf(heroMagenta.copy(alpha = 0.35f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.15f),
                                radius = size.width * 0.72f
                            )
                            onDrawBehind {
                                drawRect(aura, alpha = 0.45f + 0.45f * pulse)
                            }
                        }
                        .border(
                            width = (1.0f + 0.6f * pulse).dp,
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.35f + 0.25f * pulse), heroMagenta.copy(alpha = 0.55f))
                            ),
                            shape = RoundedCornerShape(30.dp)
                        )
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PulsingHaloDot(color = gainGreen, dotSize = 6.dp, haloSize = 14.dp, durationMillis = 1800)
                                Text(
                                    text = "FLUID LEDGER · SPOT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.85f),
                                    letterSpacing = 1.sp
                                )
                            }
                            if (hasSamples) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "DEMO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Animated Balance Display
                        AnimatedContent(
                            targetState = usdFmt.format(totalValueUsd),
                            transitionSpec = {
                                (fadeIn(tween(260)) + slideInVertically { if (isUp) it / 3 else -it / 3 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutVertically { if (isUp) -it / 3 else it / 3 })
                            },
                            label = "dcaTotalBalanceAnim"
                        ) { formatted ->
                            Text(
                                text = formatted,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-1).sp
                                ),
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(pnlAccent.copy(alpha = 0.24f))
                                        .border(0.8.dp, pnlAccent.copy(alpha = 0.65f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isUp) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown,
                                            contentDescription = null,
                                            tint = pnlAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${if (isUp) "+" else ""}${usdFmt.format(totalPnlUsd)} (${String.format(Locale.US, "%.2f%%", totalPnlPct)})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            if (lastPriceUpdateMillis > 0L) {
                                Text(
                                    text = timeFmt.format(Date(lastPriceUpdateMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            }
                        }

                        // Compact Costo Invertido vs Valor
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.22f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Costo invertido", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                Text(usdFmt.format(totalCostUsd), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Activos / Compras", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                Text("${holdings.size} monedas · ${transactions.size} movs", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }

                        // Bank-style circular quick actions (NO API settings icon, NO logros!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            LedgerCircleAction(
                                icon = Icons.Outlined.Add,
                                label = "Registrar",
                                accent = Color.White,
                                onClick = {
                                    prefillSymbolForTx = "BTC"
                                    editingTx = null
                                    showAddTxSheet = true
                                },
                                testTag = "dca_add_tx_button"
                            )
                            LedgerCircleAction(
                                icon = Icons.Outlined.ReceiptLong,
                                label = "Movs",
                                accent = Color.White,
                                onClick = { showAllTransactions = !showAllTransactions },
                                testTag = "dca_toggle_ledger_button"
                            )
                            LedgerCircleAction(
                                icon = Icons.Outlined.Refresh,
                                label = if (isRefreshingPrices) "Live..." else "Actualizar",
                                accent = Color.White,
                                isBusy = isRefreshingPrices,
                                onClick = { onRefreshPrices(false) },
                                testTag = "dca_refresh_button"
                            )
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buscar activo en Spot...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = heroPurple) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = heroPurple,
                        unfocusedBorderColor = heroPurple.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Section Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showAllTransactions) "Historial de compras (${sortedTransactions.size})" else "Posiciones Spot (${filteredHoldings.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (showAllTransactions) "Ver activos" else "Ver movs",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = heroPurple,
                        modifier = Modifier.clickable { showAllTransactions = !showAllTransactions }
                    )
                }
            }

            if (showAllTransactions) {
                if (sortedTransactions.isEmpty()) {
                    item {
                        Text(
                            text = "No hay compras registradas. Pulsa «Registrar» para añadir desde Bitget, Binance, Bybit u otro broker.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.labelSecondary
                        )
                    }
                } else {
                    items(sortedTransactions, key = { it.id }) { tx ->
                        val brandColor = parseHexColor(
                            holdings.firstOrNull { it.symbol.equals(tx.symbol, true) }?.colorHex ?: "#8B5CF6"
                        )
                        LedgerTransactionRow(
                            tx = tx,
                            brandColor = brandColor,
                            usdFmt = usdFmt,
                            onClick = {
                                editingTx = tx
                                prefillSymbolForTx = tx.symbol
                                showAddTxSheet = true
                            }
                        )
                    }
                }
            } else {
                if (filteredHoldings.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(heroPurple.copy(alpha = 0.12f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tu ledger está vacío. Registra tu primera compra Spot y el precio promedio se calculará solo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    items(filteredHoldings, key = { it.id }) { holding ->
                        val quote = liveQuotes[holding.symbol.uppercase()]
                        val livePrice = quote?.priceUsd ?: holding.avgBuyPriceUsd
                        val tickDir = priceTickDirection[holding.symbol.uppercase()] ?: 0
                        val valueUsd = holding.quantity * livePrice
                        val costUsd = holding.quantity * holding.avgBuyPriceUsd
                        val gainUsd = valueUsd - costUsd
                        val brandColor = parseHexColor(holding.colorHex)

                        val flashColor by animateColorAsState(
                            targetValue = when (tickDir) {
                                1 -> gainGreen.copy(alpha = 0.28f)
                                -1 -> lossRed.copy(alpha = 0.28f)
                                else -> brandColor.copy(alpha = 0.22f)
                            },
                            animationSpec = tween(550),
                            label = "dcaCardBorderFlash_${holding.symbol}"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (tokens.isDark) {
                                            listOf(brandColor.copy(alpha = 0.16f), Color(0xFF171324))
                                        } else {
                                            listOf(Color.White, brandColor.copy(alpha = 0.08f))
                                        }
                                    )
                                )
                                .border(
                                    width = (0.9f + 0.35f * pulse).dp,
                                    color = flashColor,
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .clickable {
                                    selectedHolding = holding
                                    onLoadAssetChart(holding, CryptoTimeframe.D1)
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("dca_holding_card_${holding.symbol.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CryptoCoinBadge(
                                symbol = holding.symbol,
                                brandColor = brandColor,
                                size = 46.dp,
                                modifier = Modifier.graphicsLayer {
                                    val s = 1f + 0.025f * pulse
                                    scaleX = s
                                    scaleY = s
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = holding.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = holding.symbol,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = brandColor
                                    )
                                }
                                Text(
                                    text = "${formatQty(holding.quantity)} ${holding.symbol} · Prom ${usdFmt.format(holding.avgBuyPriceUsd)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                AnimatedContent(
                                    targetState = usdFmt.format(valueUsd),
                                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                                    label = "dcaVal_${holding.symbol}"
                                ) { txt ->
                                    Text(
                                        text = txt,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when (tickDir) {
                                            1 -> gainGreen
                                            -1 -> lossRed
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                                Text(
                                    text = "${if (gainUsd >= 0) "+" else ""}${usdFmt.format(gainUsd)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (gainUsd >= 0) gainGreen else lossRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedHolding?.let { current ->
        val fresh = holdings.firstOrNull { it.id == current.id } ?: current
        val coinTxs = transactions.filter { it.symbol.equals(fresh.symbol, true) }
            .sortedByDescending { it.timestampMillis }
        AssetDetailSheet(
            holding = fresh,
            transactions = coinTxs,
            quote = liveQuotes[fresh.symbol.uppercase()],
            chartPoints = selectedAssetChart,
            isLoadingChart = isLoadingChart,
            onTimeframeSelected = { tf -> onLoadAssetChart(fresh, tf) },
            onAddBuy = {
                prefillSymbolForTx = fresh.symbol
                editingTx = null
                showAddTxSheet = true
            },
            onEditTransaction = { tx ->
                prefillSymbolForTx = tx.symbol
                editingTx = tx
                showAddTxSheet = true
            },
            onDeleteTransaction = onDeleteTransaction,
            onDeleteHolding = {
                onDeleteHolding(fresh)
                selectedHolding = null
            },
            onDismiss = { selectedHolding = null }
        )
    }

    if (showAddTxSheet) {
        RecordSpotPurchaseSheet(
            existing = editingTx,
            defaultSymbol = prefillSymbolForTx,
            onSave = { sym, name, ex, qty, price, fee, ts ->
                onSaveTransaction(editingTx?.id, sym, name, ex, qty, price, fee, ts)
                showAddTxSheet = false
                editingTx = null
            },
            onDelete = editingTx?.let { tx ->
                {
                    onDeleteTransaction(tx)
                    showAddTxSheet = false
                    editingTx = null
                }
            },
            onDismiss = {
                showAddTxSheet = false
                editingTx = null
            }
        )
    }
}

@Composable
private fun LedgerCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    isBusy: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.clickable(onClick = onClick).testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .border(0.9.dp, Color.White.copy(alpha = 0.28f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent)
            } else {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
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

@Composable
internal fun LedgerTransactionRow(
    tx: DcaTransaction,
    brandColor: Color,
    usdFmt: NumberFormat,
    onClick: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yy", Locale.forLanguageTag("es-ES")) }
    val cost = tx.quantity * tx.priceUsd + tx.feeUsd

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.White)
            .border(0.8.dp, brandColor.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            CryptoCoinBadge(symbol = tx.symbol, brandColor = brandColor, size = 38.dp)
            Column {
                Text(
                    text = "${tx.symbol} · ${tx.exchange}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${formatQty(tx.quantity)} @ ${usdFmt.format(tx.priceUsd)} · ${dateFmt.format(Date(tx.timestampMillis))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.labelSecondary
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = usdFmt.format(cost),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (tx.feeUsd > 0.0) {
                Text(
                    text = "Fee ${usdFmt.format(tx.feeUsd)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.labelSecondary
                )
            }
        }
    }
}

internal fun formatQty(qty: Double): String = when {
    qty >= 100 -> String.format(Locale.US, "%.2f", qty)
    qty >= 1 -> String.format(Locale.US, "%.4f", qty)
    else -> String.format(Locale.US, "%.6f", qty)
}
