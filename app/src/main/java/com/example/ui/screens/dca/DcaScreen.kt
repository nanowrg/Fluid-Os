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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ecosystem.DcaDisplayCurrency
import com.example.data.ecosystem.DcaPriceAlert
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaEquityPoint
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.data.model.EquityTimeframe
import com.example.ui.components.CryptoCoinBadge
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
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
    equityCurve: List<DcaEquityPoint>,
    equityTimeframe: EquityTimeframe,
    isLoadingEquityCurve: Boolean,
    isEquityApproximate: Boolean = false,
    bitgetConfigured: Boolean = false,
    isSyncingBitget: Boolean = false,
    displayCurrency: DcaDisplayCurrency = DcaDisplayCurrency.USD,
    fxRate: Double = 1.0,
    priceAlerts: List<DcaPriceAlert> = emptyList(),
    onSelectCurrency: (DcaDisplayCurrency) -> Unit = {},
    onAddPriceAlert: (symbol: String, targetPriceUsd: Double, above: Boolean) -> Unit = { _, _, _ -> },
    onDeletePriceAlert: (String) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onSelectEquityTimeframe: (EquityTimeframe) -> Unit,
    onEnsureSamples: () -> Unit,
    onRefreshPrices: (silent: Boolean) -> Unit,
    onRefreshEquityCurveSilent: () -> Unit = { onSelectEquityTimeframe(equityTimeframe) },
    onSyncBitget: () -> Unit = {},
    onLoadAssetChart: (DcaHolding, CryptoTimeframe) -> Unit,
    onSaveTransaction: (existingId: String?, symbol: String, name: String, exchange: String, qty: Double, priceUsd: Double, feeUsd: Double, tsMillis: Long) -> Unit,
    onDeleteTransaction: (DcaTransaction) -> Unit,
    onDeleteHolding: (DcaHolding) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val contentPadding = LocalFluidContentPadding.current

    val safeRate = if (fxRate > 0.0) fxRate else 1.0
    val displayLocale = remember(displayCurrency) {
        when (displayCurrency) {
            DcaDisplayCurrency.EUR -> Locale.GERMANY
            DcaDisplayCurrency.MXN -> Locale.forLanguageTag("es-MX")
            DcaDisplayCurrency.USD -> Locale.US
        }
    }
    val usdFmt = remember(displayCurrency, displayLocale) {
        NumberFormat.getCurrencyInstance(displayLocale).apply {
            currency = Currency.getInstance(displayCurrency.code)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedHolding by remember { mutableStateOf<DcaHolding?>(null) }
    var showAddTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<DcaTransaction?>(null) }
    var prefillSymbolForTx by remember { mutableStateOf("BTC") }
    var showAllTransactions by remember { mutableStateOf(false) }

    // Seed sample ledger once if empty, and poll live prices faster when viewing LIVE equity curve
    LaunchedEffect(Unit) {
        onEnsureSamples()
        onRefreshPrices(false)
    }
    LaunchedEffect(equityTimeframe) {
        val intervalMs = if (equityTimeframe == EquityTimeframe.LIVE) 12_000L else 15_000L
        var tick = 0
        while (true) {
            delay(intervalMs)
            onRefreshPrices(true)
            tick++
            // Refresh underlying timeframe candles every ~60s so all timeframes stay real-time
            if (equityTimeframe != EquityTimeframe.LIVE && tick % 4 == 0) {
                onRefreshEquityCurveSilent()
            }
        }
    }
    LaunchedEffect(holdings.size) {
        if (holdings.isNotEmpty() && equityCurve.size < 2) {
            onSelectEquityTimeframe(equityTimeframe)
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
    val gainGreen = Color(0xFF22C55E)
    val lossRed = Color(0xFFEF4444)

    val hasSamples = remember(holdings, transactions) {
        holdings.any { it.isSampleData } || transactions.any { it.isSampleData }
    }

    val sortedTransactions = remember(transactions) {
        transactions.sortedByDescending { it.timestampMillis }
    }

    val heroPurple = Color(0xFF7C3AED)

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
            // Concept Hero Vault Card with real-time Equity Curve embedded in the background
            item(key = "dca_concept_hero") {
                DcaConceptHeroCard(
                    totalValueUsd = totalValueUsd,
                    totalCostUsd = totalCostUsd,
                    holdingsCount = holdings.size,
                    transactionsCount = transactions.size,
                    hasSamples = hasSamples,
                    isEquityApproximate = isEquityApproximate,
                    bitgetConfigured = bitgetConfigured,
                    isSyncingBitget = isSyncingBitget,
                    isRefreshingPrices = isRefreshingPrices,
                    lastPriceUpdateMillis = lastPriceUpdateMillis,
                    equityCurve = equityCurve,
                    timeframe = equityTimeframe,
                    isLoadingEquityCurve = isLoadingEquityCurve,
                    onSelectTimeframe = onSelectEquityTimeframe,
                    onAddTransaction = {
                        prefillSymbolForTx = "BTC"
                        editingTx = null
                        showAddTxSheet = true
                    },
                    onToggleLedger = { showAllTransactions = !showAllTransactions },
                    onRefreshPrices = { onRefreshPrices(false) },
                    onSyncBitget = onSyncBitget,
                    currencyCode = displayCurrency.code,
                    fxRate = safeRate
                )
            }

            // Base currency switcher (USD / EUR / MXN)
            item(key = "dca_currency_switcher") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Divisa base:",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.labelSecondary
                    )
                    DcaDisplayCurrency.entries.forEach { curr ->
                        val active = curr == displayCurrency
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) heroPurple else heroPurple.copy(alpha = 0.14f))
                                .clickable { onSelectCurrency(curr) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("dca_currency_${curr.code.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = curr.code,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else heroPurple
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
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { showAllTransactions = !showAllTransactions }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showAllTransactions) "Ver activos" else "Ver movs",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = heroPurple
                        )
                    }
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
                            fxRate = safeRate,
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
                                    text = "${formatQty(holding.quantity)} ${holding.symbol} · Prom ${usdFmt.format(holding.avgBuyPriceUsd * safeRate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                AnimatedContent(
                                    targetState = usdFmt.format(valueUsd * safeRate),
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
                                    text = "${if (gainUsd >= 0) "+" else ""}${usdFmt.format(gainUsd * safeRate)}",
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
            currencyCode = displayCurrency.code,
            fxRate = safeRate,
            priceAlerts = priceAlerts,
            onAddPriceAlert = onAddPriceAlert,
            onDeletePriceAlert = onDeletePriceAlert,
            onRequestNotificationPermission = onRequestNotificationPermission,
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
internal fun LedgerTransactionRow(
    tx: DcaTransaction,
    brandColor: Color,
    usdFmt: NumberFormat,
    fxRate: Double = 1.0,
    onClick: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yy", Locale.forLanguageTag("es-ES")) }
    val cost = (tx.quantity * tx.priceUsd + tx.feeUsd) * fxRate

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
                    text = "${formatQty(tx.quantity)} @ ${usdFmt.format(tx.priceUsd * fxRate)} · ${dateFmt.format(Date(tx.timestampMillis))}",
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
                    text = "Fee ${usdFmt.format(tx.feeUsd * fxRate)}",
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
