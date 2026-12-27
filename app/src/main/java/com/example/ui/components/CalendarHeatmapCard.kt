package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.todayDateKey
import com.example.ui.theme.LocalFluidTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val HEATMAP_WEEKDAYS = listOf("L", "M", "X", "J", "V", "S", "D")

/**
 * Reusable iOS-styled monthly calendar with a 5-step activity heatmap.
 * Shared across Fit (Progreso) and Hábitos (Calendario).
 *
 * @param intensityByDateKey map of "yyyy-MM-dd" -> intensity in 0f..1f
 */
@Composable
fun CalendarHeatmapCard(
    title: String,
    intensityByDateKey: Map<String, Float>,
    accentColor: Color,
    selectedDateKey: String = todayDateKey(),
    onSelectDate: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    testTagPrefix: String = "heatmap"
) {
    val tokens = LocalFluidTokens.current
    var monthOffset by remember { mutableIntStateOf(0) }
    val todayKey = remember { todayDateKey() }

    val (monthLabel, cells) = remember(monthOffset) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-ES"))
        val label = fmt.format(cal.time).replaceFirstChar { it.uppercase() }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        // Monday = 0 .. Sunday = 6
        val firstDow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val list = mutableListOf<Pair<Int, String>?>()
        repeat(firstDow) { list.add(null) }
        for (day in 1..daysInMonth) {
            val key = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
            list.add(day to key)
        }
        while (list.size % 7 != 0) {
            list.add(null)
        }
        label to list
    }

    FluidCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { monthOffset -= 1 },
                        modifier = Modifier.testTag("${testTagPrefix}_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Mes anterior",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { monthOffset += 1 },
                        enabled = monthOffset < 0,
                        modifier = Modifier.testTag("${testTagPrefix}_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Mes siguiente",
                            tint = if (monthOffset < 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                HEATMAP_WEEKDAYS.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.labelSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val rows = remember(cells) { cells.chunked(7) }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        week.forEach { cell ->
                            if (cell == null) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val (dayNum, dateKey) = cell
                                val intensity = (intensityByDateKey[dateKey] ?: 0f).coerceIn(0f, 1f)
                                val isSelected = dateKey == selectedDateKey
                                val isToday = dateKey == todayKey
                                val bgColor = when {
                                    intensity <= 0.01f -> if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.045f)
                                    intensity < 0.34f -> accentColor.copy(alpha = 0.25f)
                                    intensity < 0.67f -> accentColor.copy(alpha = 0.52f)
                                    intensity < 0.99f -> accentColor.copy(alpha = 0.78f)
                                    else -> accentColor
                                }
                                val textColor = when {
                                    intensity >= 0.67f -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bgColor)
                                        .then(
                                            when {
                                                isSelected -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp))
                                                isToday -> Modifier.border(1.dp, accentColor, RoundedCornerShape(10.dp))
                                                else -> Modifier
                                            }
                                        )
                                        .clickable { onSelectDate(dateKey) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Menos",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.labelSecondary
                )
                Spacer(Modifier.size(6.dp))
                listOf(0.08f, 0.28f, 0.55f, 0.80f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(11.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (alpha < 0.1f && tokens.isDark) Color.White.copy(alpha = 0.08f)
                                else if (alpha < 0.1f) Color.Black.copy(alpha = 0.06f)
                                else accentColor.copy(alpha = alpha)
                            )
                    )
                }
                Spacer(Modifier.size(6.dp))
                Text(
                    text = "Más",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.labelSecondary
                )
            }
        }
    }
}
