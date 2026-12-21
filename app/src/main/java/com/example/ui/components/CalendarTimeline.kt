package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendar.GoogleCalendarEvent
import com.example.data.model.IdeaItem
import com.example.ui.theme.LocalFluidTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Lightweight date key (YYYY-MM-DD integers) compatible with API 24+.
 */
data class CalendarDayKey(val year: Int, val monthZeroBased: Int, val day: Int) : Comparable<CalendarDayKey> {
    override fun compareTo(other: CalendarDayKey): Int {
        if (year != other.year) return year - other.year
        if (monthZeroBased != other.monthZeroBased) return monthZeroBased - other.monthZeroBased
        return day - other.day
    }

    fun startOfDayMillis(): Long = Calendar.getInstance().apply {
        set(year, monthZeroBased, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun endOfDayMillis(): Long = startOfDayMillis() + 24L * 60L * 60_000L

    fun plusDays(offset: Int): CalendarDayKey = Calendar.getInstance().apply {
        set(year, monthZeroBased, day, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, offset)
    }.let {
        CalendarDayKey(it.get(Calendar.YEAR), it.get(Calendar.MONTH), it.get(Calendar.DAY_OF_MONTH))
    }

    fun shortWeekdayEs(): String {
        val cal = Calendar.getInstance().apply {
            set(year, monthZeroBased, day, 12, 0, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "LUN"
            Calendar.TUESDAY -> "MAR"
            Calendar.WEDNESDAY -> "MIÉ"
            Calendar.THURSDAY -> "JUE"
            Calendar.FRIDAY -> "VIE"
            Calendar.SATURDAY -> "SÁB"
            else -> "DOM"
        }
    }

    companion object {
        fun today(): CalendarDayKey = fromMillis(System.currentTimeMillis())

        fun fromMillis(millis: Long): CalendarDayKey {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return CalendarDayKey(
                year = cal.get(Calendar.YEAR),
                monthZeroBased = cal.get(Calendar.MONTH),
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

sealed interface TimelineBlockEntry {
    val id: String
    val title: String
    val startMinute: Int
    val endMinute: Int
    val isIdea: Boolean

    data class CalendarEntry(
        val event: GoogleCalendarEvent,
        override val startMinute: Int,
        override val endMinute: Int
    ) : TimelineBlockEntry {
        override val id: String get() = "gcal_${event.calendarId}_${event.id}_${event.startMillis}"
        override val title: String get() = event.title
        override val isIdea: Boolean get() = false
    }

    data class IdeaEntry(
        val idea: IdeaItem,
        override val startMinute: Int,
        override val endMinute: Int
    ) : TimelineBlockEntry {
        override val id: String get() = "idea_${idea.id}"
        override val title: String get() = idea.title.ifBlank { idea.rawText }
        override val isIdea: Boolean get() = true
    }
}

data class PositionedTimelineBlock(
    val entry: TimelineBlockEntry,
    val lane: Int,
    val totalLanes: Int
)

/**
 * Simple interval lane-packing algorithm so concurrent events split the day column width cleanly.
 */
fun packOverlappingBlocks(entries: List<TimelineBlockEntry>): List<PositionedTimelineBlock> {
    if (entries.isEmpty()) return emptyList()
    val sorted = entries.sortedWith(compareBy<TimelineBlockEntry> { it.startMinute }.thenByDescending { it.endMinute })

    // Partition into connected overlap clusters
    val clusters = mutableListOf<MutableList<TimelineBlockEntry>>()
    var currentCluster = mutableListOf<TimelineBlockEntry>()
    var clusterEnd = -1

    for (item in sorted) {
        val clampedEnd = maxOf(item.endMinute, item.startMinute + 25)
        if (currentCluster.isEmpty() || item.startMinute < clusterEnd) {
            currentCluster.add(item)
            clusterEnd = maxOf(clusterEnd, clampedEnd)
        } else {
            clusters.add(currentCluster)
            currentCluster = mutableListOf(item)
            clusterEnd = clampedEnd
        }
    }
    if (currentCluster.isNotEmpty()) clusters.add(currentCluster)

    val output = mutableListOf<PositionedTimelineBlock>()
    for (cluster in clusters) {
        val laneEnds = mutableListOf<Int>()
        val assigned = mutableListOf<Pair<TimelineBlockEntry, Int>>()
        for (item in cluster) {
            val clampedEnd = maxOf(item.endMinute, item.startMinute + 25)
            val freeLane = laneEnds.indexOfFirst { it <= item.startMinute }
            val lane = if (freeLane >= 0) {
                laneEnds[freeLane] = clampedEnd
                freeLane
            } else {
                laneEnds.add(clampedEnd)
                laneEnds.lastIndex
            }
            assigned.add(item to lane)
        }
        val total = maxOf(1, laneEnds.size)
        for ((item, lane) in assigned) {
            output.add(PositionedTimelineBlock(entry = item, lane = lane, totalLanes = total))
        }
    }
    return output
}

@Composable
fun CalendarThreeDayTimeline(
    days: List<CalendarDayKey>,
    timedEntriesByDay: Map<CalendarDayKey, List<TimelineBlockEntry>>,
    onEventClick: (GoogleCalendarEvent) -> Unit,
    onIdeaClick: (IdeaItem) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val hourHeight = 54.dp
    val hourAxisWidth = 46.dp
    val totalHeight = hourHeight * 24
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val today = remember { CalendarDayKey.today() }
    val currentMinuteOfDay = remember {
        Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
    }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary

    // Auto-scroll to 8:00 AM (or slightly before earliest event on the 3 days) once on enter
    val scrollKey = remember(days) { days.firstOrNull()?.toString().orEmpty() }
    LaunchedEffect(scrollKey) {
        val earliestMinute = timedEntriesByDay.values
            .flatten()
            .minOfOrNull { it.startMinute }
        val targetHour = when {
            earliestMinute != null && earliestMinute in 300..540 -> (earliestMinute / 60).coerceAtLeast(0)
            today in days -> ((currentMinuteOfDay / 60) - 2).coerceIn(6, 15)
            else -> 8
        }
        val targetPx = with(density) { (hourHeight * targetHour).roundToPx() }
        scrollState.scrollTo(targetPx)
    }

    val gridLineColor = if (tokens.isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        tokens.accentSolid.copy(alpha = 0.08f)
    }
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(bottom = bottomPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            // Left Hour Labels Column
            Box(
                modifier = Modifier
                    .width(hourAxisWidth)
                    .fillMaxHeight()
            ) {
                for (hour in 0..23) {
                    val label = when {
                        hour == 0 -> "12 AM"
                        hour < 12 -> "$hour AM"
                        hour == 12 -> "12 PM"
                        else -> "${hour - 12} PM"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = labelColor,
                        maxLines = 1,
                        modifier = Modifier
                            .offset {
                                val y = if (hour == 0) 2.dp.roundToPx()
                                else (hourHeight * hour - 7.dp).roundToPx()
                                IntOffset(4.dp.roundToPx(), y)
                            }
                    )
                }
            }

            // 3 Day Columns + Hour Gridlines
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(end = 10.dp)
            ) {
                val totalWidth = maxWidth
                val dayColWidth = totalWidth / days.size.coerceAtLeast(1)

                // Horizontal hour hairlines
                for (hour in 0..23) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = hourHeight * hour)
                            .height(0.6.dp)
                            .background(gridLineColor)
                    )
                }

                // Vertical day dividers
                for (i in 0 until days.size) {
                    if (i > 0) {
                        Box(
                            modifier = Modifier
                                .offset(x = dayColWidth * i)
                                .width(0.6.dp)
                                .fillMaxHeight()
                                .background(gridLineColor)
                        )
                    }
                }

                // Event blocks per day
                days.forEachIndexed { dayIndex, dayKey ->
                    val packed = remember(timedEntriesByDay[dayKey]) {
                        packOverlappingBlocks(timedEntriesByDay[dayKey].orEmpty())
                    }
                    val colStartX = dayColWidth * dayIndex

                    packed.forEach { block ->
                        val entry = block.entry
                        val startMin = entry.startMinute.coerceIn(0, 24 * 60 - 20)
                        val rawDuration = (entry.endMinute - startMin).coerceAtLeast(28)
                        val clampedDuration = minOf(rawDuration, 24 * 60 - startMin)
                        val topY = hourHeight * (startMin / 60f)
                        val blockHeight = hourHeight * (clampedDuration / 60f)

                        val laneWidth = (dayColWidth - 4.dp) / block.totalLanes
                        val laneX = colStartX + 2.dp + laneWidth * block.lane

                        val baseColor = when (entry) {
                            is TimelineBlockEntry.CalendarEntry -> when (entry.event.colorIndex % 3) {
                                1 -> secondaryAccent
                                2 -> tertiaryAccent
                                else -> tokens.accentSolid
                            }
                            is TimelineBlockEntry.IdeaEntry -> tokens.ringAccentWarm
                        }

                        val blockBg = if (entry.isIdea) {
                            if (tokens.isDark) baseColor.copy(alpha = 0.22f) else baseColor.copy(alpha = 0.14f)
                        } else {
                            if (tokens.isDark) baseColor.copy(alpha = 0.36f) else baseColor.copy(alpha = 0.18f)
                        }

                        val blockBorder = if (tokens.isDark) {
                            baseColor.copy(alpha = 0.45f)
                        } else {
                            baseColor.copy(alpha = 0.32f)
                        }

                        val titleColor = if (tokens.isDark) {
                            Color.White.copy(alpha = 0.96f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }

                        val blockShape = RoundedCornerShape(8.dp)

                        Box(
                            modifier = Modifier
                                .offset(x = laneX, y = topY + 1.dp)
                                .width((laneWidth - 2.dp).coerceAtLeast(24.dp))
                                .height((blockHeight - 2.dp).coerceAtLeast(22.dp))
                                .clip(blockShape)
                                .background(blockBg)
                                .border(0.6.dp, blockBorder, blockShape)
                                .clickable {
                                    when (entry) {
                                        is TimelineBlockEntry.CalendarEntry -> onEventClick(entry.event)
                                        is TimelineBlockEntry.IdeaEntry -> onIdeaClick(entry.idea)
                                    }
                                }
                                .testTag("calendar_block_${entry.id}")
                        ) {
                            // Crisp glowing left vertical accent bar (matching screenshot style)
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(baseColor)
                            )

                            Column(
                                modifier = Modifier
                                    .padding(start = 7.dp, end = 5.dp, top = 3.dp, bottom = 3.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (entry.isIdea) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lightbulb,
                                            contentDescription = null,
                                            tint = baseColor,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = titleColor,
                                        maxLines = if (blockHeight >= 46.dp) 3 else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (blockHeight >= 42.dp && entry is TimelineBlockEntry.CalendarEntry) {
                                    Text(
                                        text = timeFormatter.format(Date(entry.event.startMillis)),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = titleColor.copy(alpha = 0.72f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Live current-time indicator on today's column
                    if (dayKey == today) {
                        val indicatorY = hourHeight * (currentMinuteOfDay / 60f)
                        Row(
                            modifier = Modifier
                                .offset(x = colStartX - 3.dp, y = indicatorY - 4.dp)
                                .width(dayColWidth + 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentSolid)
                            )
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.6.dp)
                                    .background(tokens.accentSolid)
                            )
                        }
                    }
                }
            }
        }
    }
}
