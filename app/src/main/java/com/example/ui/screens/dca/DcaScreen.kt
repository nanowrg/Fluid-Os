package com.example.ui.screens.dca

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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.crypto.BitgetConfigState
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.ui.components.CryptoCoinBadge
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalFluidTokens
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@Composable
fun DcaScreen(
    holdings: List<DcaHolding>,
    goals: List<DcaGoal>,
    liveQuotes: Map<String, CryptoMarketQuote>,
    isRefreshingPrices: Boolean,
    selectedAssetChart: List<CryptoChartPoint>,
    isLoadingChart: Boolean,
    bitgetConfig: BitgetConfigState,
    onEnsureSamples: () -> Unit,
    onRefreshPrices: () -> Unit,
    onLoadAssetChart: (DcaHolding, CryptoTimeframe) -> Unit,
    onSaveHolding: (String?, String, String, Double, Double) -> Unit,
    onDeleteHolding: (DcaHolding) -> Unit,
    onSaveBitgetCredentials: (String, String, String) -> Boolean,
    onClearBitgetCredentials: () -> Unit,
    onClearSampleData: () -> Unit,
    onRestoreSampleData: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val shellPadding = LocalFluidContentPadding.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedHolding by remember { mutableStateOf<DcaHolding?>(null) }
    var editingHolding by remember { mutableStateOf<DcaHolding?>(null) }
    var showAddHoldingSheet by remember { mutableStateOf(false) }
    var showDcaSettingsSheet by remember { mutableStateOf(false) }
    var showGoalsSection by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        onEnsureSamples()
        onRefreshPrices()
    }

    val accentGlow = if (tokens.isDark) Color(0xFF7C4DFF) else Color(0xFF6D4AFF)
    val positiveColor = if (tokens.isDark) Color(0xFF30D158) else Color(0xFF1F9D55)
    val negativeColor = if (tokens.isDark) Color(0xFFFF453A) else Color(0xFFD92D20)

    val filteredHoldings = remember(holdings, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) holdings
        else holdings.filter {
            it.symbol.lowercase().contains(q) || it.name.lowercase().contains(q)
        }
    }

    val summary = remember(holdings, liveQuotes) {
        var totalValue = 0.0
        var totalCost = 0.0
        holdings.forEach { h ->
            val livePrice = liveQuotes[h.symbol.uppercase()]?.priceUsd ?: h.avgBuyPriceUsd
            totalValue += h.quantity * livePrice
            totalCost += h.quantity * h.avgBuyPriceUsd
        }
        val pnl = totalValue - totalCost
        val pct = if (totalCost > 0.0) (pnl / totalCost) * 100.0 else 0.0
        Triple(totalValue, pnl, pct)
    }

    val hasSampleData = remember(holdings, goals) {
        holdings.any { it.isSampleData } || goals.any { it.isSampleData }
    }

    val usdFmt = remember {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dca_screen"),
        contentPadding = PaddingValues(
            top = shellPadding.calculateTopPadding() + 6.dp,
            bottom = shellPadding.calculateBottomPadding() + 36.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // HERO BALANCE CARD (adapted from the attached crypto wallet reference)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentGlow.copy(alpha = if (tokens.isDark) 0.42f else 0.22f),
                                accentGlow.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                                if (tokens.isDark) Color(0xFF141418) else Color.White
                            )
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (tokens.isDark) 0.26f else 0.90f),
                                accentGlow.copy(alpha = 0.14f)
                            )
                        ),
                        shape = RoundedCornerShape(30.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (bitgetConfig.isConfigured) {
                                positiveColor.copy(alpha = 0.18f)
                            } else {
                                Color.White.copy(alpha = if (tokens.isDark) 0.12f else 0.72f)
                            }
                        ) {
                            Text(
                                text = when {
                                    bitgetConfig.isConfigured -> "Bitget conectada · ${bitgetConfig.maskedKeyHint}"
                                    hasSampleData -> "Ejemplo · Precios en vivo"
                                    else -> "Portfolio Spot"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (bitgetConfig.isConfigured) positiveColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        if (isRefreshingPrices) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = usdFmt.format(summary.first),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.0).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )

                    val isPos = summary.second >= 0.0
                    val pnlColor = if (isPos) positiveColor else negativeColor
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${if (isPos) "+" else "-"}${usdFmt.format(abs(summary.second))}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = pnlColor
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pnlColor.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isPos) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                    contentDescription = null,
                                    tint = pnlColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f%%", abs(summary.third)),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = pnlColor
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 4 Circular Action Buttons (matches attached reference)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DcaCircleAction(
                            icon = Icons.Outlined.Add,
                            label = "Agregar",
                            testTag = "dca_add_holding_button",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                editingHolding = null
                                showAddHoldingSheet = true
                            }
                        )
                        DcaCircleAction(
                            icon = Icons.Outlined.Refresh,
                            label = "Actualizar",
                            testTag = "dca_refresh_button",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRefreshPrices()
                            }
                        )
                        DcaCircleAction(
                            icon = Icons.Outlined.EmojiEvents,
                            label = "Logros",
                            testTag = "dca_goals_toggle_button",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showGoalsSection = !showGoalsSection
                            }
                        )
                        DcaCircleAction(
                            icon = Icons.Outlined.Settings,
                            label = "API Bitget",
                            testTag = "dca_settings_button",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showDcaSettingsSheet = true
                            }
                        )
                    }
                }
            }
        }

        // SEARCH BAR (matches reference)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Buscar crypto o par (BTC, ETH...)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.labelSecondary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = tokens.labelSecondary
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (tokens.isDark) Color(0xFF1C1C1E) else Color.White,
                    unfocusedContainerColor = if (tokens.isDark) Color(0xFF1C1C1E) else Color.White,
                    focusedBorderColor = accentGlow.copy(alpha = 0.65f),
                    unfocusedBorderColor = tokens.borderColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dca_search_input")
            )
        }

        // SPOT HOLDINGS HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Spot Portfolio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${filteredHoldings.size} activos",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.labelSecondary
                )
            }
        }

        if (filteredHoldings.isEmpty()) {
            item {
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (hasSampleData) "Sin coincidencias" else "Tu portafolio Spot está vacío",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Agrega una crypto manualmente o conecta tu API de solo lectura en Bitget desde Ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredHoldings, key = { it.id.ifBlank { it.symbol } }) { holding ->
                val quote = liveQuotes[holding.symbol.uppercase()]
                val livePrice = quote?.priceUsd ?: holding.avgBuyPriceUsd
                val valueUsd = holding.quantity * livePrice
                val costUsd = holding.quantity * holding.avgBuyPriceUsd
                val pnlUsd = valueUsd - costUsd
                val isGain = pnlUsd >= 0.0
                val brandColor = parseHexColor(holding.colorHex)

                FluidCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedHolding = holding
                            onLoadAssetChart(holding, CryptoTimeframe.D1)
                        }
                        .testTag("dca_holding_row_${holding.symbol.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CryptoCoinBadge(
                            symbol = holding.symbol,
                            brandColor = brandColor,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = holding.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatCryptoQty(holding.quantity)} ${holding.symbol.uppercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.labelSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = usdFmt.format(valueUsd),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${if (isGain) "+" else "-"}${usdFmt.format(abs(pnlUsd))}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isGain) positiveColor else negativeColor
                            )
                        }
                    }
                }
            }
        }

        // INTEGRATED LOGROS (SEMANAL / MENSUAL)
        if (showGoalsSection && goals.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Logros DCA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(goals, key = { it.id.ifBlank { it.title } }) { goal ->
                val pct = if (goal.targetUsd > 0.0) (goal.currentUsd / goal.targetUsd).toFloat().coerceIn(0f, 1f) else 0f
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (goal.achieved || pct >= 1f) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Logro completado",
                                        tint = positiveColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accentGlow.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (goal.period == "MONTHLY") "Mensual" else "Semanal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentGlow,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { pct },
                            color = if (goal.achieved || pct >= 1f) positiveColor else accentGlow,
                            trackColor = tokens.fillTertiary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${usdFmt.format(goal.currentUsd)} de ${usdFmt.format(goal.targetUsd)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                            Text(
                                text = "${(pct * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    // Asset Detail Sheet (Screen 2 of the attached reference!)
    selectedHolding?.let { holding ->
        val fresh = holdings.firstOrNull { it.id == holding.id } ?: holding
        DcaAssetDetailSheet(
            holding = fresh,
            quote = liveQuotes[fresh.symbol.uppercase()],
            chartPoints = selectedAssetChart,
            isLoadingChart = isLoadingChart,
            onTimeframeSelected = { tf -> onLoadAssetChart(fresh, tf) },
            onEditHolding = {
                selectedHolding = null
                editingHolding = fresh
                showAddHoldingSheet = true
            },
            onDeleteHolding = {
                onDeleteHolding(fresh)
                selectedHolding = null
            },
            onDismiss = { selectedHolding = null }
        )
    }

    if (showAddHoldingSheet) {
        DcaAddEditHoldingSheet(
            initial = editingHolding,
            onSave = { id, symbol, name, qty, avg ->
                onSaveHolding(id, symbol, name, qty, avg)
                showAddHoldingSheet = false
                editingHolding = null
            },
            onDismiss = {
                showAddHoldingSheet = false
                editingHolding = null
            }
        )
    }

    if (showDcaSettingsSheet) {
        DcaSettingsSheet(
            bitgetConfig = bitgetConfig,
            hasSampleData = hasSampleData,
            onSaveBitget = onSaveBitgetCredentials,
            onClearBitget = onClearBitgetCredentials,
            onClearSampleData = onClearSampleData,
            onRestoreSampleData = onRestoreSampleData,
            onDismiss = { showDcaSettingsSheet = false }
        )
    }
}

@Composable
private fun DcaCircleAction(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(50.dp)
                .clip(CircleShape)
                .background(
                    if (tokens.isDark) Color.White.copy(alpha = 0.11f)
                    else Color.White.copy(alpha = 0.85f)
                )
                .border(
                    width = 0.8.dp,
                    color = if (tokens.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.08f),
                    shape = CircleShape
                )
                .clickable(onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

internal fun formatCryptoQty(qty: Double): String = when {
    qty == 0.0 -> "0"
    qty >= 100.0 -> String.format(Locale.US, "%.2f", qty)
    qty >= 1.0 -> String.format(Locale.US, "%.4f", qty)
    else -> String.format(Locale.US, "%.5f", qty).trimEnd('0').trimEnd('.')
}
