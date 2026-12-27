package com.example.ui.screens.dca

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.crypto.BitgetConfigState
import com.example.data.model.CryptoChartPoint
import com.example.data.model.CryptoMarketQuote
import com.example.data.model.CryptoTimeframe
import com.example.data.model.DcaHolding
import com.example.ui.components.CryptoCoinBadge
import com.example.ui.components.CryptoLineChart
import com.example.ui.components.FluidSectionDivider
import com.example.ui.components.IosSheetGrabber
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalFluidTokens
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Asset detail sheet modeled directly after Screen 2 of the user's attached crypto reference:
 * colored top glow matching the selected crypto, interactive chart with glowing dot,
 * 1H/1D/1W/1M/1Y pill selector, Balance | Valor split panel, and P&L breakdown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DcaAssetDetailSheet(
    holding: DcaHolding,
    quote: CryptoMarketQuote?,
    chartPoints: List<CryptoChartPoint>,
    isLoadingChart: Boolean,
    onTimeframeSelected: (CryptoTimeframe) -> Unit,
    onEditHolding: () -> Unit,
    onDeleteHolding: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTimeframe by remember { mutableStateOf(CryptoTimeframe.D1) }
    var scrubbedPoint by remember { mutableStateOf<CryptoChartPoint?>(null) }

    val brandColor = remember(holding.colorHex) { parseHexColor(holding.colorHex) }
    val livePrice = quote?.priceUsd ?: holding.avgBuyPriceUsd
    val displayPrice = scrubbedPoint?.priceUsd ?: livePrice
    val valueUsd = holding.quantity * livePrice
    val costUsd = holding.quantity * holding.avgBuyPriceUsd
    val pnlUsd = valueUsd - costUsd
    val pnlPct = if (costUsd > 0.0) (pnlUsd / costUsd) * 100.0 else 0.0
    val change24h = quote?.change24hPct ?: 0.0
    val isPosChange = change24h >= 0.0
    val positiveColor = if (tokens.isDark) Color(0xFF30D158) else Color(0xFF1F9D55)
    val negativeColor = if (tokens.isDark) Color(0xFFFF453A) else Color(0xFFD92D20)
    val changeColor = if (isPosChange) positiveColor else negativeColor

    val usdFmt = remember {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = if (displayPrice < 2.0) 4 else 2
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (tokens.isDark) Color(0xFF0B0B0F) else Color(0xFFF6F6FA),
        scrimColor = tokens.sheetScrimColor,
        shape = tokens.sheetShape,
        dragHandle = { IosSheetGrabber() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            brandColor.copy(alpha = if (tokens.isDark) 0.28f else 0.14f),
                            Color.Transparent
                        ),
                        endY = 460f
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row: Badge + Name + % Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CryptoCoinBadge(symbol = holding.symbol, brandColor = brandColor, size = 50.dp)
                    Column {
                        Text(
                            text = "${holding.symbol.uppercase()} (${holding.name})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = usdFmt.format(displayPrice),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = changeColor.copy(alpha = 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isPosChange) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                            contentDescription = null,
                            tint = changeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f%%", abs(change24h)),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = changeColor
                        )
                    }
                }
            }

            // Interactive Line Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoadingChart && chartPoints.isEmpty()) {
                    CircularProgressIndicator(color = brandColor)
                } else {
                    CryptoLineChart(
                        points = chartPoints,
                        lineColor = if (tokens.isDark) Color(0xFFFDE047).takeIf { holding.symbol.equals("ETH", true) } ?: brandColor else brandColor,
                        onScrubPoint = { scrubbedPoint = it },
                        modifier = Modifier.fillMaxWidth().height(185.dp)
                    )
                }
            }

            // Timeframe pills: 1H, 1D, 1W, 1M, 1Y
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CryptoTimeframe.entries.forEach { tf ->
                    val selected = tf == selectedTimeframe
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) brandColor
                                else if (tokens.isDark) Color.White.copy(alpha = 0.08f)
                                else Color.Black.copy(alpha = 0.06f)
                            )
                            .clickable {
                                selectedTimeframe = tf
                                onTimeframeSelected(tf)
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("dca_tf_${tf.label.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tf.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Balance | Valor split panel (matches reference)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (tokens.isDark) Color(0xFF1C1C1E) else Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Balance", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${formatCryptoQty(holding.quantity)} ${holding.symbol.uppercase()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(36.dp)
                                .background(tokens.separatorColor)
                        )
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Valor", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = usdFmt.format(valueUsd),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    FluidSectionDivider()

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Costo promedio", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = usdFmt.format(holding.avgBuyPriceUsd),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Ganancia total", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            Spacer(Modifier.height(2.dp))
                            val pnlColor = if (pnlUsd >= 0) positiveColor else negativeColor
                            Text(
                                text = "${if (pnlUsd >= 0) "+" else "-"}${usdFmt.format(abs(pnlUsd))} (${String.format(Locale.US, "%.1f%%", abs(pnlPct))})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = pnlColor
                            )
                        }
                    }
                }
            }

            // Bottom CTAs matching reference
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDeleteHolding,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar")
                }
                Button(
                    onClick = onEditHolding,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Editar / DCA", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DcaAddEditHoldingSheet(
    initial: DcaHolding?,
    onSave: (String?, String, String, Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var symbol by remember(initial) { mutableStateOf(initial?.symbol ?: "BTC") }
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var qtyText by remember(initial) { mutableStateOf(initial?.quantity?.toString() ?: "") }
    var avgText by remember(initial) { mutableStateOf(initial?.avgBuyPriceUsd?.toString() ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.elevatedSurface,
        scrimColor = tokens.sheetScrimColor,
        shape = tokens.sheetShape,
        dragHandle = { IosSheetGrabber() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Nueva posición Spot" else "Editar ${initial.symbol}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = symbol,
                onValueChange = { symbol = it.uppercase().take(10) },
                label = { Text("Símbolo (BTC, ETH, SOL...)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre (opcional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it },
                label = { Text("Cantidad en Spot") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = avgText,
                onValueChange = { avgText = it },
                label = { Text("Precio promedio de compra (USD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val qty = qtyText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val avg = avgText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    if (symbol.isNotBlank() && qty >= 0.0 && avg >= 0.0) {
                        onSave(initial?.id, symbol, name, qty, avg)
                    }
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Guardar posición", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DcaSettingsSheet(
    bitgetConfig: BitgetConfigState,
    hasSampleData: Boolean,
    onSaveBitget: (String, String, String) -> Boolean,
    onClearBitget: () -> Unit,
    onClearSampleData: () -> Unit,
    onRestoreSampleData: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var apiKey by remember { mutableStateOf("") }
    var secretKey by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var confirmClearDemo by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.elevatedSurface,
        scrimColor = tokens.sheetScrimColor,
        shape = tokens.sheetShape,
        dragHandle = { IosSheetGrabber() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Ajustes DCA & Bitget API",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (tokens.isDark) Color(0xFF2C2C2E) else Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (bitgetConfig.isConfigured) {
                            "API guardada (${bitgetConfig.maskedKeyHint}) · Cifrada en Keystore"
                        } else {
                            "Usa únicamente una llave Read-Only (Solo lectura)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Las credenciales se cifran localmente con Android Keystore y nunca se suben a la nube ni a Firestore. La lectura automática de Spot de Bitget se activará cuando configures tus llaves.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.labelSecondary
                    )
                }
            }

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("Bitget API Key") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = secretKey,
                onValueChange = { secretKey = it },
                label = { Text("Secret Key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                label = { Text("Passphrase") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (bitgetConfig.isConfigured) {
                    OutlinedButton(
                        onClick = onClearBitget,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Desconectar")
                    }
                }
                Button(
                    onClick = {
                        if (onSaveBitget(apiKey, secretKey, passphrase)) {
                            apiKey = ""
                            secretKey = ""
                            passphrase = ""
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(48.dp),
                    enabled = apiKey.isNotBlank() && secretKey.isNotBlank() && passphrase.isNotBlank()
                ) {
                    Text("Guardar API")
                }
            }

            FluidSectionDivider()

            Text(
                text = "Datos de ejemplo",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            if (hasSampleData) {
                if (!confirmClearDemo) {
                    OutlinedButton(
                        onClick = { confirmClearDemo = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dca_clear_demo_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Borrar datos de ejemplo")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { confirmClearDemo = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancelar")
                        }
                        Button(
                            onClick = {
                                onClearSampleData()
                                confirmClearDemo = false
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Sí, borrar")
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        onRestoreSampleData()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cargar datos de ejemplo")
                }
            }
        }
    }
}
