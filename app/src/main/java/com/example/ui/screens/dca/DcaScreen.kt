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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableIntStateOf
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

private enum class DcaInnerTab(val label: String) {
    PORTFOLIO("Portafolio"),
    MOVEMENTS("Movimientos")
}

/**
 * AMOLED Material Expressive portfolio viewer for Spot DCA tracking.
 * Strictly 2 tabs: Portafolio & Movimientos (no Alertas UI per user preference).
 * API credentials for Bitget & SimpleFX live strictly in Ajustes (device-local Keystore).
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
    simpleFxConfigured: Boolean = false,
    isSyncingSimpleFx: Boolean = false,
    displayCurrency: DcaDisplayCurrency = DcaDisplayCurrency.USD,
    fxRate: Double = 1.0,
    onSelectEquityTimeframe: (EquityTimeframe) -> Unit,
    onEnsureSamples: () -> Unit,
    onRefreshPrices: (silent: Boolean) -> Unit,
    onRefreshEquityCurveSilent: () -> Unit = { onSelectEquityTimeframe(equityTimeframe) },
    onSyncBitget: () -> Unit = {},
    onSyncSimpleFx: () -> Unit = {},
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
    val monthFmt = remember { SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-ES")) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedHolding by remember { mutableStateOf<DcaHolding?>(null) }
    var showAddTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<DcaTransaction?>(null) }
    var prefillSymbolForTx by remember { mutableStateOf("BTC") }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    val activeTab = DcaInnerTab.entries[activeTabIndex]

    var selectedExchangeFilter by remember { mutableStateOf("ALL") }
    var selectedSymbolFilter by remember { mutableStateOf("ALL") }

    // Seed sample ledger once if empty, and poll live prices faster when viewing LIVE equity curve
    LaunchedEffect(Unit) {
        onEnsureSamples()
        onRefreshPrices(false)
    }
    val isResumed by com.example.ui.components.rememberIsAppResumed()
    LaunchedEffect(equityTimeframe, isResumed) {
        if (!isResumed) return@LaunchedEffect
        val intervalMs = if (equityTimeframe == EquityTimeframe.LIVE) 12_000L else 15_000L
        var tick = 0
        while (true) {
            delay(intervalMs)
            onRefreshPrices(true)
            tick++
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

    val pulse = com.example.ui.components.rememberLifecycleGatedPulse(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 2400,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        staticValue = 0.5f,
        label = "dcaLedgerPulse"
    )

    val sortedHoldings = remember(holdings, liveQuotes) {
        holdings.sortedByDescending { h -> h.quantity * (liveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd) }
    }
    val filteredHoldings = remember(sortedHoldings, searchQuery) {
        val q = searchQuery.trim().lowercase()
        sortedHoldings.filter { q.isEmpty() || it.symbol.lowercase().contains(q) || it.name.lowercase().contains(q) }
    }

    val totalValueUsd = remember(holdings, liveQuotes) {
        holdings.sumOf { h -> h.quantity * (liveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd) }
    }
    val totalCostUsd = remember(holdings) {
        holdings.sumOf { h -> h.quantity * h.avgBuyPriceUsd }
    }
    val totalPnlUsd = totalValueUsd - totalCostUsd
    val totalPnlPct = if (totalCostUsd > 0.0) (totalPnlUsd / totalCostUsd) * 100.0 else 0.0

    val gainGreen = Color(0xFF22C55E)
    val lossRed = Color(0xFFEF4444)
    val heroPurple = Color(0xFF7C3AED)
    val neonViolet = if (tokens.isDark) Color(0xFFB388FF) else heroPurple

    val hasSamples = remember(holdings, transactions) {
        holdings.any { it.isSampleData } || transactions.any { it.isSampleData }
    }

    val sortedTransactions = remember(transactions) {
        transactions.sortedByDescending { it.timestampMillis }
    }
    val availableExchanges = remember(sortedTransactions) {
        sortedTransactions.map { it.exchange.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }
    val availableSymbols = remember(sortedTransactions) {
        sortedTransactions.map { it.symbol.uppercase() }.distinct().sorted()
    }
    val filteredTransactions = remember(sortedTransactions, selectedExchangeFilter, selectedSymbolFilter) {
        sortedTransactions.filter { tx ->
            val matchEx = selectedExchangeFilter == "ALL" || tx.exchange.equals(selectedExchangeFilter, ignoreCase = true)
            val matchSym = selectedSymbolFilter == "ALL" || tx.symbol.equals(selectedSymbolFilter, ignoreCase = true)
            matchEx && matchSym
        }
    }
    val transactionsByMonth = remember(filteredTransactions, monthFmt) {
        filteredTransactions.groupBy { tx ->
            monthFmt.format(Date(tx.timestampMillis)).replaceFirstChar { it.uppercase() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (tokens.isDark) {
                        listOf(
                            Color(0xFF34106D).copy(alpha = 0.56f),
                            Color(0xFF07040D),
                            Color(0xFF000000)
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
                    simpleFxConfigured = simpleFxConfigured,
                    isSyncingSimpleFx = isSyncingSimpleFx,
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
                    onToggleLedger = {
                        activeTabIndex = if (activeTabIndex == 0) 1 else 0
                    },
                    onRefreshPrices = { onRefreshPrices(false) },
                    onSyncBitget = onSyncBitget,
                    onSyncSimpleFx = onSyncSimpleFx,
                    currencyCode = displayCurrency.code,
                    fxRate = safeRate
                )
            }

            // 2-Tab Pill Switcher: Portafolio | Movimientos (no Alertas tab)
            item(key = "dca_inner_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(if (tokens.isDark) Color.White.copy(alpha = 0.06f) else heroPurple.copy(alpha = 0.08f))
                        .border(0.8.dp, neonViolet.copy(alpha = 0.24f), RoundedCornerShape(50))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DcaInnerTab.entries.forEachIndexed { idx, tab ->
                        val selected = activeTabIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) heroPurple else Color.Transparent)
                                .clickable { activeTabIndex = idx }
                                .testTag("dca_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (tab == DcaInnerTab.MOVEMENTS) "${tab.label} (${transactions.size})" else tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else neonViolet
                            )
                        }
                    }
                }
            }

            if (activeTab == DcaInnerTab.PORTFOLIO) {
                // Segmented Neon Allocation Bar + Legend
                if (sortedHoldings.isNotEmpty() && totalValueUsd > 0.0) {
                    item(key = "dca_allocation_bar") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (tokens.isDark) Color(0xFF0E0A16) else Color.White)
                                .border(0.9.dp, neonViolet.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Distribución del portafolio",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${sortedHoldings.size} activos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = neonViolet,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                sortedHoldings.forEach { h ->
                                    val valUsd = h.quantity * (liveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd)
                                    val weight = (valUsd / totalValueUsd).toFloat().coerceAtLeast(0.02f)
                                    Box(
                                        modifier = Modifier
                                            .weight(weight)
                                            .height(10.dp)
                                            .background(parseHexColor(h.colorHex))
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(sortedHoldings, key = { "alloc_${it.id}" }) { h ->
                                    val valUsd = h.quantity * (liveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd)
                                    val pct = (valUsd / totalValueUsd) * 100.0
                                    val color = parseHexColor(h.colorHex)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                        Text(
                                            text = "${h.symbol} ${String.format(Locale.US, "%.0f%%", pct)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Summary Card: Invertido / Valor / PnL
                item(key = "dca_compact_summary") {
                    val isProfit = totalPnlUsd >= 0.0
                    val pnlColor = if (isProfit) gainGreen else lossRed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (tokens.isDark) Color(0xFF0E0A16) else Color.White)
                            .border(0.8.dp, neonViolet.copy(alpha = 0.20f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Invertido", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            Text(usdFmt.format(totalCostUsd * safeRate), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Actual", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            Text(usdFmt.format(totalValueUsd * safeRate), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("PnL total", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            Text(
                                text = "${if (isProfit) "+" else ""}${String.format(Locale.US, "%.1f%%", totalPnlPct)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = pnlColor
                            )
                        }
                    }
                }

                // Search bar
                item(key = "dca_search_bar") {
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

                item(key = "dca_positions_header") {
                    Text(
                        text = "Posiciones (${filteredHoldings.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (filteredHoldings.isEmpty()) {
                    item(key = "dca_positions_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(heroPurple.copy(alpha = 0.12f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tu portafolio está vacío. Registra una compra o sincroniza Bitget / SimpleFX desde Ajustes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    items(filteredHoldings, key = { it.id }) { holding ->
                        val quote = liveQuotes[holding.symbol.uppercase()]
                        val livePrice = quote?.priceUsd ?: holding.avgBuyPriceUsd
                        val change24h = quote?.change24hPct
                        val tickDir = priceTickDirection[holding.symbol.uppercase()] ?: 0
                        val valueUsd = holding.quantity * livePrice
                        val costUsd = holding.quantity * holding.avgBuyPriceUsd
                        val gainUsd = valueUsd - costUsd
                        val gainPct = if (costUsd > 0.0) (gainUsd / costUsd) * 100.0 else 0.0
                        val brandColor = parseHexColor(holding.colorHex)

                        val flashColor by animateColorAsState(
                            targetValue = when (tickDir) {
                                1 -> gainGreen.copy(alpha = 0.40f)
                                -1 -> lossRed.copy(alpha = 0.40f)
                                else -> brandColor.copy(alpha = 0.24f)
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
                                            listOf(brandColor.copy(alpha = 0.16f), Color(0xFF141020))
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                    if (change24h != null && change24h != 0.0) {
                                        val cColor = if (change24h >= 0) gainGreen else lossRed
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(cColor.copy(alpha = 0.16f))
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "${if (change24h >= 0) "↗" else "↘"} ${String.format(Locale.US, "%.1f%%", change24h)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = cColor
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${formatQty(holding.quantity)} ${holding.symbol} · Prom ${usdFmt.format(holding.avgBuyPriceUsd * safeRate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary
                                )
                                Text(
                                    text = "Actual: ${usdFmt.format(livePrice * safeRate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary.copy(alpha = 0.85f)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                    text = "${if (gainUsd >= 0) "+" else ""}${usdFmt.format(gainUsd * safeRate)} (${String.format(Locale.US, "%.1f%%", gainPct)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (gainUsd >= 0) gainGreen else lossRed
                                )
                            }
                        }
                    }
                }
            } else {
                // MOVIMIENTOS TAB: Filter chips + month-grouped ledger with subtotal
                item(key = "dca_tx_exchange_filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterPillChip(
                                label = "Todos exch.",
                                selected = selectedExchangeFilter == "ALL",
                                accent = heroPurple,
                                onClick = { selectedExchangeFilter = "ALL" }
                            )
                        }
                        items(availableExchanges, key = { it }) { ex ->
                            FilterPillChip(
                                label = ex,
                                selected = selectedExchangeFilter.equals(ex, ignoreCase = true),
                                accent = heroPurple,
                                onClick = { selectedExchangeFilter = ex }
                            )
                        }
                    }
                }

                if (availableSymbols.size > 1) {
                    item(key = "dca_tx_symbol_filters") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterPillChip(
                                    label = "Todas",
                                    selected = selectedSymbolFilter == "ALL",
                                    accent = neonViolet,
                                    onClick = { selectedSymbolFilter = "ALL" }
                                )
                            }
                            items(availableSymbols, key = { it }) { sym ->
                                val c = holdings.firstOrNull { it.symbol.equals(sym, true) }?.colorHex?.let { parseHexColor(it) } ?: neonViolet
                                FilterPillChip(
                                    label = sym,
                                    selected = selectedSymbolFilter.equals(sym, ignoreCase = true),
                                    accent = c,
                                    onClick = { selectedSymbolFilter = sym }
                                )
                            }
                        }
                    }
                }

                if (filteredTransactions.isEmpty()) {
                    item(key = "dca_tx_empty") {
                        Text(
                            text = "No hay movimientos con estos filtros. Pulsa «Registrar» para añadir compras de Bitget, SimpleFX, Binance u otro broker.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.labelSecondary
                        )
                    }
                } else {
                    transactionsByMonth.forEach { (monthLabel, monthTxs) ->
                        val monthTotalUsd = monthTxs.sumOf { it.quantity * it.priceUsd + it.feeUsd }
                        item(key = "dca_month_$monthLabel") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = monthLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = neonViolet
                                )
                                Text(
                                    text = "Subtotal: ${usdFmt.format(monthTotalUsd * safeRate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.labelSecondary
                                )
                            }
                        }
                        items(monthTxs, key = { it.id }) { tx ->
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
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent else accent.copy(alpha = 0.14f))
            .border(0.8.dp, if (selected) accent else accent.copy(alpha = 0.28f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else accent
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
    val isApiExchange = tx.exchange.equals("Bitget", true) || tx.exchange.equals("SimpleFX", true)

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
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            CryptoCoinBadge(symbol = tx.symbol, brandColor = brandColor, size = 38.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tx.symbol} · ${tx.exchange}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isApiExchange) Color(0xFF38BDF8).copy(alpha = 0.16f)
                                else Color.White.copy(alpha = if (tokens.isDark) 0.10f else 0.08f)
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (tx.isSampleData) "Demo" else if (isApiExchange) "Exchange" else "Manual",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (isApiExchange && !tx.isSampleData) Color(0xFF38BDF8) else tokens.labelSecondary
                        )
                    }
                }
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
