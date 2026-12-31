package com.example.ui.screens.fit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FitSmokeConfig
import com.example.data.model.FitSmokeDay
import com.example.data.model.todayDateKey
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class SmokeMilestone(val label: String, val hours: Double)

private val SMOKE_MILESTONES = listOf(
    SmokeMilestone("Pulso y presión arterial", 0.33),
    SmokeMilestone("CO en sangre normal", 12.0),
    SmokeMilestone("Olfato y gusto mejoran", 48.0),
    SmokeMilestone("Respiración más libre", 72.0),
    SmokeMilestone("Circulación mejorada", 336.0),
    SmokeMilestone("Capacidad pulmonar ↑", 720.0)
)

/**
 * Intentionally minimal Smoke-Free tracker:
 * NO SOS button and NO cravings history per user instructions.
 */
@Composable
fun FitSmokeFreeTab(
    config: FitSmokeConfig?,
    smokeDays: List<FitSmokeDay>,
    accentColor: Color,
    onToggleDayStatus: (dateKey: String, newStatus: String) -> Unit,
    onRegisterRelapse: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val contentPadding = LocalFluidContentPadding.current
    val smokedColor = Color(0xFFEF4444)

    val effectiveQuit = config?.quitMillis ?: remember { System.currentTimeMillis() }
    val cigsPerDay = config?.cigsPerDay ?: 10L
    val packPrice = config?.packPrice ?: 5.0
    val cigsPerPack = (config?.cigsPerPack ?: 20L).coerceAtLeast(1L)

    val isResumed by com.example.ui.components.rememberIsAppResumed()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isResumed) {
        nowMillis = System.currentTimeMillis()
        if (!isResumed) return@LaunchedEffect
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    var showRelapseConfirm by remember { mutableStateOf(false) }
    var monthOffset by remember { mutableIntStateOf(0) }

    val cleanMs = (nowMillis - effectiveQuit).coerceAtLeast(0L)
    val days = cleanMs / 86_400_000L
    val hours = (cleanMs % 86_400_000L) / 3_600_000L
    val minutes = (cleanMs % 3_600_000L) / 60_000L
    val seconds = (cleanMs % 60_000L) / 1000L
    val totalHours = cleanMs / 3_600_000.0
    val cigsAvoided = (totalHours / 24.0) * cigsPerDay
    val moneySaved = (cigsAvoided / cigsPerPack.toDouble()) * packPrice
    val moneyFmt = remember { NumberFormat.getCurrencyInstance(Locale.US) }

    val statusByDate = remember(smokeDays) { smokeDays.associate { it.dateKey to it.status } }
    val cleanDaysCount = remember(smokeDays) { smokeDays.count { it.status == "CLEAN" } }
    val smokedDaysCount = remember(smokeDays) { smokeDays.count { it.status == "SMOKED" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Sin humo",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.heroTextColor
                )
                Text(
                    text = "Control simple de días limpios",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.labelSecondary
                )
            }
        }

        // Milestone-reactive Clean Counter + 3-KPI Compact Strip
        item {
            val milestoneAlpha = when {
                days >= 30 -> 0.85f
                days >= 7 -> 0.62f
                days >= 3 -> 0.44f
                days >= 1 -> 0.30f
                else -> 0.18f
            }
            val milestoneTag = when {
                days >= 30 -> "HITO 30D+"
                days >= 7 -> "HITO 7D"
                days >= 3 -> "HITO 3D"
                days >= 1 -> "HITO 24H"
                else -> "EN MARCHA"
            }
            val bestCleanStreak = remember(smokeDays, days) {
                val sortedClean = smokeDays.filter { it.status == "CLEAN" }.map { it.dateKey }.sorted()
                var best = 0
                var run = 0
                var prev: Calendar? = null
                sortedClean.forEach { dk ->
                    val d = com.example.util.DateFormats.parseIsoDate(dk) ?: return@forEach
                    val c = Calendar.getInstance().apply { time = d }
                    val prevCal = prev
                    val next = prevCal != null && ((c.timeInMillis - prevCal.timeInMillis) in 70_000_000L..100_000_000L)
                    run = if (next) run + 1 else 1
                    if (run > best) best = run
                    prev = c
                }
                maxOf(best, days.toInt())
            }
            val smokePulse = com.example.ui.components.rememberSubtlePulse(0.82f, 1.0f, 2200, "smokeHeroPulse")

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FluidCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = (1.0f + if (days >= 7) 0.5f else 0f).dp,
                            color = accentColor.copy(alpha = (milestoneAlpha * smokePulse).coerceIn(0.14f, 0.90f)),
                            shape = RoundedCornerShape(24.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accentColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "SIN HUMO · $milestoneTag",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        Text(
                            text = "${days}d : %02dh : %02dm : %02ds".format(hours, minutes, seconds),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${cigsAvoided.toInt()} cigarrillos evitados",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.labelSecondary
                        )
                        OutlinedButton(
                            onClick = { showRelapseConfirm = true },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fit_smoke_reset_button")
                        ) {
                            Icon(Icons.Outlined.RestartAlt, null, Modifier.size(18.dp))
                            Spacer(Modifier.padding(3.dp))
                            Text("Reiniciar contador (marcar hoy)")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (tokens.isDark) Color(0xFF0A0A0E) else Color.White.copy(alpha = 0.90f))
                            .border(0.8.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("$cleanDaysCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accentColor)
                        Text("Días limpios", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (tokens.isDark) Color(0xFF0A0A0E) else Color.White.copy(alpha = 0.90f))
                            .border(0.8.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${bestCleanStreak}d", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accentColor)
                        Text("Racha máx.", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (tokens.isDark) Color(0xFF0A0A0E) else Color.White.copy(alpha = 0.90f))
                            .border(0.8.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(moneyFmt.format(moneySaved), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor, maxLines = 1)
                        Text("Ahorro est.", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                    }
                }
            }
        }

        // Clean vs Smoked Calendar Heatmap
        item {
            SmokeHeatmapCalendar(
                statusByDate = statusByDate,
                monthOffset = monthOffset,
                cleanColor = accentColor,
                smokedColor = smokedColor,
                onPrevMonth = { monthOffset -= 1 },
                onNextMonth = { if (monthOffset < 0) monthOffset += 1 },
                onTapDay = { dk ->
                    val current = statusByDate[dk]
                    val next = if (current == "CLEAN") "SMOKED" else "CLEAN"
                    onToggleDayStatus(dk, next)
                }
            )
        }

        // Stats + Milestones
        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Hitos de salud", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Limpios: $cleanDaysCount · Fumados: $smokedDaysCount", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                    }
                    SMOKE_MILESTONES.forEach { m ->
                        val frac = (totalHours / m.hours).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(m.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                Text("${(frac * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                color = accentColor,
                                trackColor = accentColor.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRelapseConfirm) {
        AlertDialog(
            onDismissRequest = { showRelapseConfirm = false },
            title = { Text("¿Reiniciar contador?") },
            text = { Text("Se marcará el día de hoy en el calendario y el cronómetro empezará de cero.") },
            confirmButton = {
                TextButton(onClick = {
                    onRegisterRelapse()
                    showRelapseConfirm = false
                }) { Text("Reiniciar") }
            },
            dismissButton = {
                TextButton(onClick = { showRelapseConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SmokeHeatmapCalendar(
    statusByDate: Map<String, String>,
    monthOffset: Int,
    cleanColor: Color,
    smokedColor: Color,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTapDay: (String) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val todayKey = com.example.ui.components.rememberTodayDateKey()
    val (monthLabel, cells) = remember(monthOffset, todayKey) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        val label = com.example.util.DateFormats.formatMonthYearEs(cal.time)
            .replaceFirstChar { it.uppercase() }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val list = mutableListOf<Pair<Int, String>?>()
        repeat(firstDow) { list.add(null) }
        for (d in 1..daysInMonth) {
            list.add(d to String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, d))
        }
        while (list.size % 7 != 0) list.add(null)
        label to list
    }

    FluidCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Calendario limpio / fumado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("$monthLabel · Toca un día para alternar", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                }
                Row {
                    IconButton(onClick = onPrevMonth) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Mes anterior") }
                    IconButton(onClick = onNextMonth, enabled = monthOffset < 0) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Mes siguiente")
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("L", "M", "X", "J", "V", "S", "D").forEach { d ->
                    Text(d, style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { cell ->
                        if (cell == null) {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val (dayNum, dk) = cell
                            val isFuture = dk > todayKey
                            val st = statusByDate[dk]
                            val bg = when {
                                isFuture -> if (tokens.isDark) Color.White.copy(alpha = 0.025f) else Color.Black.copy(alpha = 0.025f)
                                st == "CLEAN" -> cleanColor
                                st == "SMOKED" -> smokedColor
                                else -> if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
                            }
                            val fg = when {
                                isFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
                                st != null -> Color.White
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .then(if (dk == todayKey) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp)) else Modifier)
                                    .clickable(enabled = !isFuture) { onTapDay(dk) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dayNum.toString(), fontSize = 11.sp, fontWeight = if (dk == todayKey) FontWeight.Bold else FontWeight.Medium, color = fg)
                            }
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(cleanColor))
                Spacer(Modifier.padding(2.dp))
                Text("Limpio", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                Spacer(Modifier.padding(6.dp))
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(smokedColor))
                Spacer(Modifier.padding(2.dp))
                Text("Fumado", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
            }
        }
    }
}
