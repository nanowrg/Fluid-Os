package com.example.ui.screens.dca

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ecosystem.DcaPriceAlert
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.ui.components.CryptoCoinBadge
import com.example.ui.components.CryptoLineChart
import com.example.ui.components.IosSheetGrabber
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalFluidTokens
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.Locale

private val EXCHANGE_PRESETS = listOf("Bitget", "Binance", "Bybit", "Kraken", "Coinbase", "Otro")
private val COIN_PRESETS = listOf("BTC", "ETH", "SOL", "USDC", "USDT", "BNB", "XRP", "ADA")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailSheet(
    holding: DcaHolding,
    transactions: List<DcaTransaction>,
    quote: CryptoMarketQuote?,
    chartPoints: List<CryptoChartPoint>,
    isLoadingChart: Boolean,
    currencyCode: String = "USD",
    fxRate: Double = 1.0,
    priceAlerts: List<DcaPriceAlert> = emptyList(),
    onAddPriceAlert: (symbol: String, targetPriceUsd: Double, above: Boolean) -> Unit = { _, _, _ -> },
    onDeletePriceAlert: (String) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onTimeframeSelected: (CryptoTimeframe) -> Unit,
    onAddBuy: () -> Unit,
    onEditTransaction: (DcaTransaction) -> Unit,
    onDeleteTransaction: (DcaTransaction) -> Unit,
    onDeleteHolding: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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

    var timeframe by remember { mutableStateOf(CryptoTimeframe.D1) }
    var scrubbed by remember { mutableStateOf<CryptoChartPoint?>(null) }
    var alertTargetText by remember(holding.symbol) { mutableStateOf("") }
    var alertAbove by remember(holding.symbol) { mutableStateOf(true) }

    val brandColor = remember(holding.colorHex) { parseHexColor(holding.colorHex) }
    val livePrice = quote?.priceUsd ?: holding.avgBuyPriceUsd
    val displayPrice = scrubbed?.priceUsd ?: livePrice
    val totalValue = holding.quantity * livePrice
    val totalCost = holding.quantity * holding.avgBuyPriceUsd
    val pnlUsd = totalValue - totalCost
    val pnlPct = if (totalCost > 0.0) (pnlUsd / totalCost) * 100.0 else 0.0
    val isUp = pnlUsd >= 0.0
    val pnlColor = if (isUp) Color(0xFF22C55E) else Color(0xFFEF4444)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        dragHandle = { IosSheetGrabber() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CryptoCoinBadge(symbol = holding.symbol, brandColor = brandColor, size = 48.dp)
                    Column {
                        Text("${holding.symbol} (${holding.name})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${formatQty(holding.quantity)} ${holding.symbol}", style = MaterialTheme.typography.bodySmall, color = tokens.labelSecondary)
                    }
                }
                IconButton(onClick = onDeleteHolding) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Eliminar activo", tint = MaterialTheme.colorScheme.error)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(usdFmt.format(displayPrice * safeRate), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pnlColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${if (isUp) "↑" else "↓"} ${String.format(Locale.US, "%.2f%%", pnlPct)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = pnlColor
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(brandColor.copy(alpha = if (tokens.isDark) 0.14f else 0.08f), Color.Transparent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isLoadingChart) {
                    CircularProgressIndicator(color = brandColor)
                } else {
                    CryptoLineChart(
                        points = chartPoints,
                        lineColor = if (isUp) Color(0xFF22C55E) else Color(0xFFF59E0B),
                        onScrubPoint = { scrubbed = it },
                        modifier = Modifier.fillMaxWidth().height(190.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CryptoTimeframe.entries.forEach { tf ->
                    val active = tf == timeframe
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable {
                                timeframe = tf
                                onTimeframeSelected(tf)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) Color(0xFF7C3AED) else if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tf.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (active) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // 4-Metric Ledger Summary
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailMetric("Balance", formatQty(holding.quantity), Modifier.weight(1f))
                DetailMetric("Valor", usdFmt.format(totalValue * safeRate), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailMetric("Costo prom.", usdFmt.format(holding.avgBuyPriceUsd * safeRate), Modifier.weight(1f))
                DetailMetric("Ganancia", "${if (isUp) "+" else ""}${usdFmt.format(pnlUsd * safeRate)}", Modifier.weight(1f), valueColor = pnlColor)
            }

            // Native Price Alerts Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (tokens.isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.NotificationsActive, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(18.dp))
                    Text("Alertas de precio ($currencyCode)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(true to "↑ Arriba", false to "↓ Abajo").forEach { (isAboveOpt, label) ->
                        val sel = alertAbove == isAboveOpt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) Color(0xFF7C3AED) else Color(0xFF7C3AED).copy(alpha = 0.12f))
                                .clickable { alertAbove = isAboveOpt },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color.White else Color(0xFF7C3AED)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = alertTargetText,
                        onValueChange = { alertTargetText = it },
                        label = { Text("Objetivo ($currencyCode)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("dca_alert_target_input")
                    )
                    Button(
                        onClick = {
                            val entered = alertTargetText.replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (entered > 0.0) {
                                onRequestNotificationPermission()
                                onAddPriceAlert(holding.symbol, entered / safeRate, alertAbove)
                                alertTargetText = ""
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        modifier = Modifier.height(50.dp).testTag("dca_alert_add_button")
                    ) {
                        Text("Crear", fontWeight = FontWeight.Bold)
                    }
                }
                val assetAlerts = priceAlerts.filter { it.symbol.equals(holding.symbol, ignoreCase = true) }
                assetAlerts.forEach { alert ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF7C3AED).copy(alpha = 0.08f))
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${if (alert.above) "↑" else "↓"} ${usdFmt.format(alert.targetPriceUsd * safeRate)}" + if (alert.triggered) " · Disparada" else "",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { onDeletePriceAlert(alert.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Eliminar alerta", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Button(
                onClick = onAddBuy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Registrar compra de ${holding.symbol}", fontWeight = FontWeight.Bold)
            }

            Text(
                text = "Compras registradas (${transactions.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (transactions.isEmpty()) {
                Text(
                    text = "Aún no hay compras individuales para esta moneda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.labelSecondary
                )
            } else {
                transactions.forEach { tx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            LedgerTransactionRow(
                                tx = tx,
                                brandColor = brandColor,
                                usdFmt = usdFmt,
                                fxRate = safeRate,
                                onClick = { onEditTransaction(tx) }
                            )
                        }
                        IconButton(
                            onClick = { onDeleteTransaction(tx) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Eliminar compra",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DetailMetric(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    val tokens = LocalFluidTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordSpotPurchaseSheet(
    existing: DcaTransaction?,
    defaultSymbol: String,
    onSave: (symbol: String, name: String, exchange: String, qty: Double, priceUsd: Double, feeUsd: Double, tsMillis: Long) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var symbol by remember(existing?.id, defaultSymbol) { mutableStateOf(existing?.symbol ?: defaultSymbol) }
    var exchange by remember(existing?.id) { mutableStateOf(existing?.exchange ?: "Bitget") }
    var qtyText by remember(existing?.id) { mutableStateOf(existing?.quantity?.toString().orEmpty()) }
    var priceText by remember(existing?.id) { mutableStateOf(existing?.priceUsd?.toString().orEmpty()) }
    var feeText by remember(existing?.id) { mutableStateOf(existing?.feeUsd?.takeIf { it > 0 }?.toString().orEmpty()) }
    var validationError by remember(existing?.id) { mutableStateOf<String?>(null) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.forLanguageTag("es-ES")) }
    var effectiveTs by remember(existing?.id) { mutableStateOf(existing?.timestampMillis ?: System.currentTimeMillis()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        dragHandle = { IosSheetGrabber() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Registrar compra Spot" else "Editar compra Spot",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "El precio promedio y el balance se recalculan automáticamente.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(COIN_PRESETS) { coin ->
                    val selected = symbol.equals(coin, true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color(0xFF7C3AED) else Color(0xFF7C3AED).copy(alpha = 0.12f))
                            .clickable { symbol = coin }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(coin, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (selected) Color.White else Color(0xFF7C3AED))
                    }
                }
            }

            OutlinedTextField(
                value = symbol,
                onValueChange = { symbol = it.uppercase().take(10) },
                label = { Text("Símbolo (ej. BTC, ETH)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EXCHANGE_PRESETS) { ex ->
                    val selected = exchange.equals(ex, true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color(0xFF4F46E5) else Color(0xFF4F46E5).copy(alpha = 0.12f))
                            .clickable { exchange = ex }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(ex, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (selected) Color.White else Color(0xFF4F46E5))
                    }
                }
            }

            OutlinedTextField(
                value = exchange,
                onValueChange = { exchange = it.take(30) },
                label = { Text("Exchange o broker") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it },
                label = { Text("Cantidad comprada") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text("Precio de compra (USD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = feeText,
                onValueChange = { feeText = it },
                label = { Text("Comisión opcional (USD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .clickable {
                        val cal = Calendar.getInstance().apply { timeInMillis = effectiveTs }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(Calendar.YEAR, y)
                                cal.set(Calendar.MONTH, m)
                                cal.set(Calendar.DAY_OF_MONTH, d)
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        cal.set(Calendar.HOUR_OF_DAY, h)
                                        cal.set(Calendar.MINUTE, min)
                                        cal.set(Calendar.SECOND, 0)
                                        effectiveTs = cal.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Fecha y hora de compra", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(dateFmt.format(Date(effectiveTs)), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Icon(Icons.Outlined.CalendarToday, contentDescription = "Cambiar fecha y hora", tint = Color(0xFF7C3AED), modifier = Modifier.size(20.dp))
            }

            validationError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val q = qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val p = priceText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val f = feeText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    when {
                        symbol.isBlank() -> validationError = "Ingresa el símbolo de la criptomoneda (ej. BTC)."
                        q <= 0.0 -> validationError = "Ingresa una cantidad comprada mayor a 0."
                        p <= 0.0 -> validationError = "Ingresa un precio de compra válido en USD."
                        f < 0.0 -> validationError = "La comisión no puede ser negativa."
                        else -> {
                            validationError = null
                            onSave(symbol.trim().uppercase(), "", exchange.trim().ifEmpty { "Otro" }, q, p, f, effectiveTs)
                        }
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (existing == null) "Guardar compra" else "Actualizar compra", fontWeight = FontWeight.Bold)
            }

            if (onDelete != null) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Eliminar esta compra", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
