package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calendar.CalendarAuthOutcome
import com.example.calendar.GoogleCalendarAuth
import com.example.calendar.GoogleCalendarEvent
import com.example.data.model.IdeaItem
import com.example.ui.components.CalendarDayKey
import com.example.ui.components.CalendarThreeDayTimeline
import com.example.ui.components.FluidCard
import com.example.ui.components.IosSheetGrabber
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.SageGlassCircleButton
import com.example.ui.components.TimelineBlockEntry
import com.example.ui.theme.LocalFluidTokens
import com.example.viewmodel.GoogleCalendarUiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val WEEKDAY_LETTERS_ES = listOf("L", "M", "X", "J", "V", "S", "D")

@Composable
fun CalendarScreen(
    calendarState: GoogleCalendarUiState,
    allIdeas: List<IdeaItem>,
    onSyncWithToken: (accessToken: String, timeMinMillis: Long, timeMaxMillis: Long) -> Unit,
    onRefreshIfAuthorized: (timeMinMillis: Long, timeMaxMillis: Long) -> Unit,
    onAuthError: (String) -> Unit,
    onOpenIdea: (IdeaItem) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val shellPadding = LocalFluidContentPadding.current

    val today = remember { CalendarDayKey.today() }
    var visibleYear by remember { mutableIntStateOf(today.year) }
    var visibleMonth by remember { mutableIntStateOf(today.monthZeroBased) }
    var selectedDay by remember { mutableStateOf(today) }
    var inspectedEvent by remember { mutableStateOf<GoogleCalendarEvent?>(null) }

    val (windowStart, windowEnd) = remember(visibleYear, visibleMonth) {
        val start = Calendar.getInstance().apply {
            set(visibleYear, visibleMonth, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -7)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(visibleYear, visibleMonth, 1, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
            add(Calendar.MONTH, 1)
            add(Calendar.DAY_OF_YEAR, 10)
        }.timeInMillis
        start to end
    }

    LaunchedEffect(visibleYear, visibleMonth) {
        onRefreshIfAuthorized(windowStart, windowEnd)
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            GoogleCalendarAuth.extractTokenFromConsentResult(context, result.data)
                .onSuccess { token ->
                    onSyncWithToken(token, windowStart, windowEnd)
                }
                .onFailure { err ->
                    onAuthError(err.localizedMessage ?: "No se pudo conectar Google Calendar.")
                }
        } else {
            onAuthError("Autorización de Google Calendar cancelada.")
        }
    }

    val launchCalendarSync = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            when (val outcome = GoogleCalendarAuth.requestAccessToken(context)) {
                is CalendarAuthOutcome.Authorized -> onSyncWithToken(outcome.accessToken, windowStart, windowEnd)
                is CalendarAuthOutcome.NeedsConsent -> consentLauncher.launch(outcome.intentSenderRequest)
                is CalendarAuthOutcome.Failed -> onAuthError(outcome.message)
            }
        }
    }

    // Build 3-day focus window anchored on selectedDay
    val focusDays = remember(selectedDay) {
        listOf(selectedDay, selectedDay.plusDays(1), selectedDay.plusDays(2))
    }
    val focusDaySet = remember(focusDays) { focusDays.toSet() }

    val shiftMonth: (Int) -> Unit = { delta ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val cal = Calendar.getInstance().apply {
            set(visibleYear, visibleMonth, 1, 12, 0, 0)
            add(Calendar.MONTH, delta)
        }
        visibleYear = cal.get(Calendar.YEAR)
        visibleMonth = cal.get(Calendar.MONTH)
        selectedDay = if (visibleYear == today.year && visibleMonth == today.monthZeroBased) {
            today
        } else {
            CalendarDayKey(visibleYear, visibleMonth, 1)
        }
    }

    // Compute month grid weeks (Monday-first, matching L M X J V S D)
    val monthWeeks = remember(visibleYear, visibleMonth) {
        buildMonthWeeks(visibleYear, visibleMonth)
    }

    // Group events and scheduled ideas by day
    val allDayEventsByDay = remember(calendarState.events) {
        val map = mutableMapOf<CalendarDayKey, MutableList<GoogleCalendarEvent>>()
        for (ev in calendarState.events) {
            if (!ev.isAllDay) continue
            var cursor = CalendarDayKey.fromMillis(ev.startMillis)
            val endExclusive = CalendarDayKey.fromMillis(ev.endMillis)
            var guard = 0
            while (cursor < endExclusive && guard < 45) {
                map.getOrPut(cursor) { mutableListOf() }.add(ev)
                cursor = cursor.plusDays(1)
                guard++
            }
        }
        map
    }

    val daysWithEvents = remember(calendarState.events, allIdeas) {
        val set = HashSet<CalendarDayKey>()
        for (ev in calendarState.events) {
            var cursor = CalendarDayKey.fromMillis(ev.startMillis)
            val endKey = if (ev.isAllDay) {
                CalendarDayKey.fromMillis(ev.endMillis - 1L)
            } else {
                CalendarDayKey.fromMillis(ev.endMillis)
            }
            var guard = 0
            while (cursor <= endKey && guard < 45) {
                set.add(cursor)
                cursor = cursor.plusDays(1)
                guard++
            }
        }
        for (idea in allIdeas) {
            if (idea.completed) continue
            if (idea.dueAtMillis > 0L) set.add(CalendarDayKey.fromMillis(idea.dueAtMillis))
            if (idea.reminderAtMillis > 0L) set.add(CalendarDayKey.fromMillis(idea.reminderAtMillis))
        }
        set
    }

    val timedEntriesByDay = remember(calendarState.events, allIdeas, focusDays) {
        val map = mutableMapOf<CalendarDayKey, MutableList<TimelineBlockEntry>>()
        for (day in focusDays) {
            val dayStart = day.startOfDayMillis()
            val dayEnd = day.endOfDayMillis()
            val list = mutableListOf<TimelineBlockEntry>()

            for (ev in calendarState.events) {
                if (ev.isAllDay) continue
                if (ev.startMillis < dayEnd && ev.endMillis > dayStart) {
                    val startClamped = maxOf(ev.startMillis, dayStart)
                    val endClamped = minOf(ev.endMillis, dayEnd)
                    val startMin = ((startClamped - dayStart) / 60_000L).toInt().coerceIn(0, 1430)
                    val endMin = ((endClamped - dayStart) / 60_000L).toInt().coerceIn(startMin + 20, 1440)
                    list.add(TimelineBlockEntry.CalendarEntry(ev, startMin, endMin))
                }
            }

            // Include Fluid OS ideas with explicit reminder time or due date in this day
            for (idea in allIdeas) {
                if (idea.completed) continue
                val targetMillis = when {
                    idea.reminderAtMillis in dayStart until dayEnd -> idea.reminderAtMillis
                    idea.dueAtMillis in dayStart until dayEnd -> {
                        val cal = Calendar.getInstance().apply { timeInMillis = idea.dueAtMillis }
                        // End-of-day due dates show nicely at 18:00 or actual time if earlier
                        if (cal.get(Calendar.HOUR_OF_DAY) == 23 && cal.get(Calendar.MINUTE) >= 55) {
                            dayStart + 18L * 60L * 60_000L
                        } else {
                            idea.dueAtMillis
                        }
                    }
                    else -> continue
                }
                val startMin = ((targetMillis - dayStart) / 60_000L).toInt().coerceIn(0, 1400)
                val dur = idea.estimatedMinutes.toInt().coerceIn(30, 90)
                list.add(TimelineBlockEntry.IdeaEntry(idea, startMin, minOf(1440, startMin + dur)))
            }

            map[day] = list
        }
        map
    }

    val monthTitle = remember(visibleYear, visibleMonth) {
        val cal = Calendar.getInstance().apply {
            set(visibleYear, visibleMonth, 1, 12, 0, 0)
        }
        val fmt = SimpleDateFormat("LLLL", Locale.forLanguageTag("es-ES"))
        fmt.format(cal.time).replaceFirstChar { it.uppercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = shellPadding.calculateTopPadding())
            .testTag("calendar_screen")
    ) {
        // Top header bar matching screenshot: Today icon | Bold centered Month | Sync icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SageGlassCircleButton(
                icon = Icons.Outlined.Today,
                contentDescription = "Ir a hoy",
                visualSize = 38.dp,
                iconSize = 18.dp,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    visibleYear = today.year
                    visibleMonth = today.monthZeroBased
                    selectedDay = today
                },
                testTag = "calendar_today_button"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { shiftMonth(-1) },
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Mes anterior",
                        tint = tokens.heroSubTextColor
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp
                        ),
                        color = tokens.heroTextColor
                    )
                    if (visibleYear != today.year) {
                        Text(
                            text = "$visibleYear",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.heroSubTextColor
                        )
                    }
                }
                IconButton(
                    onClick = { shiftMonth(1) },
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Mes siguiente",
                        tint = tokens.heroSubTextColor
                    )
                }
            }

            if (calendarState.isSyncing) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = tokens.accentSolid,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                SageGlassCircleButton(
                    icon = if (calendarState.isConnected) Icons.Outlined.Sync else Icons.Outlined.CalendarMonth,
                    contentDescription = if (calendarState.isConnected) "Actualizar Google Calendar" else "Conectar Google Calendar",
                    tint = if (calendarState.isConnected) tokens.accentSolid else MaterialTheme.colorScheme.onSurface,
                    visualSize = 38.dp,
                    iconSize = 18.dp,
                    onClick = { launchCalendarSync() },
                    testTag = "calendar_sync_button"
                )
            }
        }

        // Month card container (weekday letters + grid with 3-day focus capsule band)
        FluidCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            accentTintColor = tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.12f else 0.06f),
            pulseAccent = true,
            pulseColor = tokens.accentSolid
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Weekday letters header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    WEEKDAY_LETTERS_ES.forEach { letter ->
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = tokens.heroSubTextColor.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Month grid with translucent 3-day focus capsule band
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
            monthWeeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    week.forEachIndexed { idx, day ->
                        val isInCurrentMonth = day.monthZeroBased == visibleMonth && day.year == visibleYear
                        val isInFocusStrip = day in focusDaySet
                        val isSelectedAnchor = day == selectedDay
                        val isToday = day == today
                        val hasEvents = day in daysWithEvents

                        val prevInStrip = idx > 0 && week[idx - 1] in focusDaySet
                        val nextInStrip = idx < week.lastIndex && week[idx + 1] in focusDaySet

                        val bandShape = RoundedCornerShape(
                            topStart = if (prevInStrip) 0.dp else 14.dp,
                            bottomStart = if (prevInStrip) 0.dp else 14.dp,
                            topEnd = if (nextInStrip) 0.dp else 14.dp,
                            bottomEnd = if (nextInStrip) 0.dp else 14.dp
                        )
                        val bandBg = if (isInFocusStrip) {
                            tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.25f else 0.13f)
                        } else {
                            Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(bandShape)
                                .background(bandBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedDay = day
                                    if (!isInCurrentMonth) {
                                        visibleYear = day.year
                                        visibleMonth = day.monthZeroBased
                                    }
                                }
                                .testTag("calendar_day_${day.year}_${day.monthZeroBased}_${day.day}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 30.dp, height = 25.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSelectedAnchor -> tokens.accentSolid
                                                isToday && !isInFocusStrip -> tokens.accentSolid.copy(alpha = 0.20f)
                                                else -> Color.Transparent
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${day.day}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = when {
                                                isSelectedAnchor || isToday -> FontWeight.Bold
                                                isInCurrentMonth -> FontWeight.Medium
                                                else -> FontWeight.Normal
                                            }
                                        ),
                                        color = when {
                                            isSelectedAnchor -> tokens.onAccentSolid
                                            isInCurrentMonth -> tokens.heroTextColor
                                            else -> tokens.heroSubTextColor.copy(alpha = 0.34f)
                                        }
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                !hasEvents -> Color.Transparent
                                                isSelectedAnchor -> tokens.onAccentSolid.copy(alpha = 0.85f)
                                                else -> tokens.accentSolid
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        }

        // Compact connect / error pill banner when Google Calendar is not yet connected
        if (!calendarState.isConnected || calendarState.errorMessage != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (tokens.isDark) {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                } else {
                    Color.White.copy(alpha = 0.78f)
                },
                border = BorderStroke(0.8.dp, tokens.borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Event,
                        contentDescription = null,
                        tint = if (calendarState.errorMessage != null) MaterialTheme.colorScheme.error else tokens.accentSolid,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = calendarState.errorMessage
                            ?: "Conecta Google Calendar para ver tus eventos aquí",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { launchCalendarSync() },
                        enabled = !calendarState.isSyncing,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentSolid,
                            contentColor = tokens.onAccentSolid
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_connect_button")
                    ) {
                        Text(
                            text = if (calendarState.errorMessage != null) "Reintentar" else "Conectar",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 3-Day Timeline Card
        FluidCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 3-Day Column Header Row + All-day pills (matching SUN 9 | MON 10 | TUE [11])
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 46.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
            focusDays.forEach { day ->
                val isSelected = day == selectedDay
                val allDayList = allDayEventsByDay[day].orEmpty()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedDay = day
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = day.shortWeekdayEs(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) tokens.heroTextColor else tokens.heroSubTextColor
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isSelected) tokens.accentSolid else Color.Transparent)
                                .padding(horizontal = if (isSelected) 7.dp else 2.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${day.day}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) tokens.onAccentSolid else tokens.heroTextColor
                            )
                        }
                    }

                    // All-day event strips right below day header
                    allDayList.take(2).forEach { ev ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.42f else 0.19f))
                                .clickable { inspectedEvent = ev }
                                .padding(horizontal = 6.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = ev.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (tokens.isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (allDayList.size > 2) {
                        Text(
                            text = "+${allDayList.size - 2} más",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = tokens.heroSubTextColor
                        )
                    }
                }
            }
        }

        // Subtle divider above timeline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(
                    if (tokens.isDark) Color.White.copy(alpha = 0.10f)
                    else tokens.accentSolid.copy(alpha = 0.10f)
                )
        )

                // Scrollable 3-day hourly time-block timeline
                CalendarThreeDayTimeline(
                    days = focusDays,
                    timedEntriesByDay = timedEntriesByDay,
                    onEventClick = { ev -> inspectedEvent = ev },
                    onIdeaClick = onOpenIdea,
                    bottomPadding = shellPadding.calculateBottomPadding() + 20.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    inspectedEvent?.let { ev ->
        CalendarEventDetailSheet(
            event = ev,
            onOpenExternal = { url ->
                if (url.startsWith("https://")) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            },
            onDismiss = { inspectedEvent = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarEventDetailSheet(
    event: GoogleCalendarEvent,
    onOpenExternal: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFmt = remember { SimpleDateFormat("EEEE d 'de' MMMM", Locale.forLanguageTag("es-ES")) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val whenLabel = remember(event) {
        val dayStr = dateFmt.format(Date(event.startMillis)).replaceFirstChar { it.uppercase() }
        if (event.isAllDay) {
            "$dayStr · Todo el día"
        } else {
            "$dayStr · ${timeFmt.format(Date(event.startMillis))} – ${timeFmt.format(Date(event.endMillis))}"
        }
    }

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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(tokens.accentSolid)
                )
                Text(
                    text = event.calendarName,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.accentSolid
                )
            }

            Text(
                text = event.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = whenLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (event.location.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = event.location,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (event.description.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.7.dp, tokens.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (event.htmlLink.startsWith("https://")) {
                    Button(
                        onClick = { onOpenExternal(event.htmlLink) },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentSolid,
                            contentColor = tokens.onAccentSolid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("calendar_open_google_event")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir en Google Calendar")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cerrar")
                }
            }
        }
    }
}

private fun buildMonthWeeks(year: Int, monthZeroBased: Int): List<List<CalendarDayKey>> {
    val firstOfMonth = Calendar.getInstance().apply {
        set(year, monthZeroBased, 1, 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    // Convert Java DAY_OF_WEEK (Sun=1..Sat=7) to Monday-first offset (Mon=0..Sun=6)
    val dayOfWeek = firstOfMonth.get(Calendar.DAY_OF_WEEK)
    val leadingOffset = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
    val daysInMonth = firstOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = ((leadingOffset + daysInMonth + 6) / 7) * 7

    val startCal = (firstOfMonth.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, -leadingOffset)
    }

    val allDays = ArrayList<CalendarDayKey>(totalCells)
    repeat(totalCells) {
        allDays.add(
            CalendarDayKey(
                year = startCal.get(Calendar.YEAR),
                monthZeroBased = startCal.get(Calendar.MONTH),
                day = startCal.get(Calendar.DAY_OF_MONTH)
            )
        )
        startCal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return allDays.chunked(7)
}
