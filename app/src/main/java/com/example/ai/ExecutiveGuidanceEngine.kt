package com.example.ai

import com.example.calendar.GoogleCalendarEvent
import com.example.data.model.BioEnergyLevel
import com.example.data.model.CalendarGapWindow
import com.example.data.model.ExecutiveBrief
import com.example.data.model.ExecutiveGuidanceSignal
import com.example.data.model.GuidanceActionType
import com.example.data.model.GuidanceSeverity
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure, zero-latency executive guidance engine that continuously evaluates
 * workload, deadlines, energy level, calendar free gaps, stale projects,
 * inbox clutter, and un-broken complex tasks to surface automatic guidance
 * without requiring the user to ask or prompt anything.
 */
object ExecutiveGuidanceEngine {

    fun evaluate(
        ideas: List<IdeaItem>,
        projectBreakdown: List<ProjectAnalyticsItem>,
        calendarEvents: List<GoogleCalendarEvent>,
        energy: BioEnergyLevel,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): ExecutiveBrief {
        val pending = ideas.filter { !it.completed }
        if (pending.isEmpty()) {
            val nextGap = findNextFreeGap(calendarEvents, nowMillis, timeZone)
            return ExecutiveBrief(
                healthScore = 100,
                healthLabel = "Óptimo",
                nextFreeGap = nextGap,
                signals = emptyList(),
                generatedAtMillis = nowMillis
            )
        }

        val endOfToday = endOfDayMillis(nowMillis, timeZone)
        val overdue = pending.filter { it.dueAtMillis > 0L && it.dueAtMillis < nowMillis }
        val dueToday = pending.filter { it.dueAtMillis in nowMillis..endOfToday }
        val urgentCount = pending.count { it.priority == PriorityLevel.URGENT }
        val staleProjects = projectBreakdown.filter { it.isAbandoned && it.pendingIdeas > 0 }
        val unassigned = pending.filter { it.projectId.isBlank() }
        val offlinePending = pending.filter { it.aiPending }

        val loadMinutesToday = (overdue + dueToday)
            .distinctBy { it.id }
            .sumOf { it.estimatedMinutes.toInt().coerceAtLeast(5) }

        val nextGap = findNextFreeGap(calendarEvents, nowMillis, timeZone)
        val bestIdea = pickNextBestIdea(pending, energy, nextGap, nowMillis, endOfToday)
        val suggestedBestMinutes = suggestFocusDuration(bestIdea, energy, nextGap)

        val signals = mutableListOf<ExecutiveGuidanceSignal>()

        // 1. Overdue risk alert
        if (overdue.isNotEmpty()) {
            val topOverdue = overdue.sortedWith(
                compareByDescending<IdeaItem> { it.priorityScore }.thenBy { it.dueAtMillis }
            ).first()
            signals.add(
                ExecutiveGuidanceSignal(
                    id = "overdue_${topOverdue.id}",
                    severity = GuidanceSeverity.CRITICAL,
                    categoryLabel = "Vencida (${overdue.size})",
                    title = topOverdue.title.ifBlank { topOverdue.rawText },
                    detail = if (overdue.size == 1) {
                        "Prioridad inmediata para liberar presión."
                    } else {
                        "Hay ${overdue.size - 1} más vencidas en cola."
                    },
                    actionLabel = "Foco",
                    actionType = GuidanceActionType.START_FOCUS,
                    targetIdeaId = topOverdue.id,
                    suggestedMinutes = topOverdue.estimatedMinutes.toInt().coerceIn(10, 45)
                )
            )
        }

        // 2. Optimal next best action (energy + calendar gap aware)
        if (bestIdea != null && (overdue.isEmpty() || overdue.first().id != bestIdea.id)) {
            val gapText = nextGap?.let { gap ->
                "Libre ${formatHm(gap.startMillis, timeZone)}–${formatHm(gap.endMillis, timeZone)} (${gap.durationMinutes}m)"
            }
            val detail = when {
                gapText != null -> "$gapText · Energía ${energy.labelEs.lowercase()}"
                bestIdea.dueAtMillis in nowMillis..endOfToday -> "Vence hoy · ~${bestIdea.estimatedMinutes}m"
                else -> "Alineada a energía ${energy.labelEs.lowercase()} · ~${bestIdea.estimatedMinutes}m"
            }
            signals.add(
                ExecutiveGuidanceSignal(
                    id = "next_best_${bestIdea.id}",
                    severity = GuidanceSeverity.OPTIMAL,
                    categoryLabel = "Siguiente paso",
                    title = bestIdea.title.ifBlank { bestIdea.rawText },
                    detail = detail,
                    actionLabel = "${suggestedBestMinutes}m",
                    actionType = GuidanceActionType.START_FOCUS,
                    targetIdeaId = bestIdea.id,
                    suggestedMinutes = suggestedBestMinutes
                )
            )
        }

        // 3. Overload guard when today's commitments exceed sustainable focus capacity
        if (loadMinutesToday >= 240 || urgentCount >= 5) {
            signals.add(
                ExecutiveGuidanceSignal(
                    id = "overload_guard",
                    severity = GuidanceSeverity.HIGH,
                    categoryLabel = "Capacidad",
                    title = if (loadMinutesToday >= 240) {
                        "${loadMinutesToday / 60}h ${loadMinutesToday % 60}m cargadas hoy"
                    } else {
                        "$urgentCount ideas marcadas críticas"
                    },
                    detail = "Aplaza tareas medias para proteger foco real.",
                    actionLabel = "Ver hoy",
                    actionType = GuidanceActionType.OPEN_CALENDAR
                )
            )
        }

        // 4. Complex task auto-breakdown candidate
        val breakdownCandidate = pending
            .filter {
                it.subtasks.isEmpty() &&
                    (it.estimatedMinutes >= 45L || it.priorityScore >= 78L) &&
                    it.id != bestIdea?.id
            }
            .maxByOrNull { it.priorityScore * 2 + it.estimatedMinutes }
        if (breakdownCandidate != null) {
            signals.add(
                ExecutiveGuidanceSignal(
                    id = "breakdown_${breakdownCandidate.id}",
                    severity = GuidanceSeverity.INFO,
                    categoryLabel = "Descomponer",
                    title = breakdownCandidate.title.ifBlank { breakdownCandidate.rawText },
                    detail = "~${breakdownCandidate.estimatedMinutes}m sin pasos definidos.",
                    actionLabel = "Dividir",
                    actionType = GuidanceActionType.BREAKDOWN_IDEA,
                    targetIdeaId = breakdownCandidate.id
                )
            )
        }

        // 5. Stale project recovery
        staleProjects.maxByOrNull { it.daysSinceActivity }?.let { coldest ->
            signals.add(
                ExecutiveGuidanceSignal(
                    id = "stale_${coldest.project.id}",
                    severity = GuidanceSeverity.HIGH,
                    categoryLabel = "Proyecto frío",
                    title = coldest.project.name,
                    detail = "${coldest.daysSinceActivity}d sin avance · ${coldest.pendingIdeas} pendientes.",
                    actionLabel = "Abrir",
                    actionType = GuidanceActionType.OPEN_PROJECT,
                    targetProjectId = coldest.project.id
                )
            )
        }

        // 6. Offline AI queue / inbox hygiene
        if (offlinePending.isNotEmpty()) {
            signals.add(
                ExecutiveGuidanceSignal(
                    id = "sync_offline_ai",
                    severity = GuidanceSeverity.INFO,
                    categoryLabel = "IA pendiente",
                    title = "${offlinePending.size} ${if (offlinePending.size == 1) "idea sin" else "ideas sin"} clasificar",
                    detail = "Conecta IA para asignar prioridad y área.",
                    actionLabel = "Clasificar",
                    actionType = GuidanceActionType.SYNC_OFFLINE_AI
                )
            )
        } else if (unassigned.size >= 4) {
            unassigned.maxByOrNull { it.priorityScore }?.let { sample ->
                signals.add(
                    ExecutiveGuidanceSignal(
                        id = "inbox_triage",
                        severity = GuidanceSeverity.INFO,
                        categoryLabel = "Bandeja",
                        title = "${unassigned.size} ideas sin proyecto",
                        detail = "Organiza las prioritarias para despejar foco.",
                        actionLabel = "Ver",
                        actionType = GuidanceActionType.OPEN_IDEA,
                        targetIdeaId = sample.id
                    )
                )
            }
        }

        val healthScore = computeHealthScore(
            overdueCount = overdue.size,
            staleProjectsCount = staleProjects.size,
            loadMinutesToday = loadMinutesToday,
            unassignedCount = unassigned.size,
            pendingCount = pending.size
        )
        val healthLabel = when {
            healthScore >= 85 -> "Óptimo"
            healthScore >= 68 -> "Estable"
            healthScore >= 48 -> "Ajustar"
            else -> "Saturado"
        }

        val orderedSignals = signals
            .sortedBy { severityRank(it.severity) }
            .take(4)

        return ExecutiveBrief(
            healthScore = healthScore,
            healthLabel = healthLabel,
            loadMinutesToday = loadMinutesToday,
            overdueCount = overdue.size,
            dueTodayCount = dueToday.size,
            staleProjectsCount = staleProjects.size,
            nextFreeGap = nextGap,
            nextBestIdeaId = bestIdea?.id.orEmpty(),
            nextBestIdeaTitle = bestIdea?.let { it.title.ifBlank { it.rawText } }.orEmpty(),
            nextBestMinutes = suggestedBestMinutes,
            signals = orderedSignals,
            generatedAtMillis = nowMillis
        )
    }

    /**
     * Finds the next free window of at least 20 minutes between now and 20:00 today
     * based on non-all-day Google Calendar events. Returns null when no timed events exist
     * or the day's work window is already over.
     */
    fun findNextFreeGap(
        events: List<GoogleCalendarEvent>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): CalendarGapWindow? {
        val timedToday = events
            .filter { !it.isAllDay && it.endMillis > nowMillis }
            .sortedBy { it.startMillis }
        if (timedToday.isEmpty()) return null

        val workEnd = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        if (nowMillis >= workEnd) return null

        var cursor = nowMillis
        for (ev in timedToday) {
            if (ev.startMillis >= workEnd) break
            if (ev.startMillis > cursor) {
                val gapMin = (ev.startMillis - cursor) / 60_000L
                if (gapMin >= 20L) {
                    return CalendarGapWindow(startMillis = cursor, endMillis = ev.startMillis)
                }
            }
            if (ev.endMillis > cursor) {
                cursor = ev.endMillis
            }
        }

        val remainingMin = (workEnd - cursor) / 60_000L
        return if (remainingMin >= 20L) {
            CalendarGapWindow(startMillis = cursor, endMillis = workEnd)
        } else {
            null
        }
    }

    private fun pickNextBestIdea(
        pending: List<IdeaItem>,
        energy: BioEnergyLevel,
        nextGap: CalendarGapWindow?,
        nowMillis: Long,
        endOfToday: Long
    ): IdeaItem? {
        val maxFit = when {
            nextGap != null -> nextGap.durationMinutes.coerceAtMost(energy.idealMaxMinutes)
            else -> energy.idealMaxMinutes
        }
        return pending.maxByOrNull { idea ->
            var weight = idea.priorityScore.toInt()
            if (idea.dueAtMillis in 1L until nowMillis) weight += 35
            else if (idea.dueAtMillis in nowMillis..endOfToday) weight += 22

            val est = idea.estimatedMinutes.toInt().coerceAtLeast(5)
            when (energy) {
                BioEnergyLevel.LOW -> {
                    if (est <= 20) weight += 28 else weight -= (est - 20) / 3
                }
                BioEnergyLevel.HIGH -> {
                    if (est >= 30) weight += 18
                }
                BioEnergyLevel.BALANCED -> {
                    if (est <= maxFit) weight += 16
                }
            }
            if (nextGap != null && est <= nextGap.durationMinutes) {
                weight += 14
            }
            weight
        }
    }

    private fun suggestFocusDuration(
        idea: IdeaItem?,
        energy: BioEnergyLevel,
        nextGap: CalendarGapWindow?
    ): Int {
        val base = when (energy) {
            BioEnergyLevel.LOW -> (idea?.estimatedMinutes?.toInt() ?: 15).coerceIn(10, 20)
            BioEnergyLevel.BALANCED -> (idea?.estimatedMinutes?.toInt() ?: 25).coerceIn(15, 35)
            BioEnergyLevel.HIGH -> (idea?.estimatedMinutes?.toInt() ?: 45).coerceIn(25, 60)
        }
        return if (nextGap != null) {
            base.coerceAtMost(nextGap.durationMinutes.coerceAtLeast(10))
        } else {
            base
        }
    }

    private fun computeHealthScore(
        overdueCount: Int,
        staleProjectsCount: Int,
        loadMinutesToday: Int,
        unassignedCount: Int,
        pendingCount: Int
    ): Int {
        var score = 100
        score -= (overdueCount * 12).coerceAtMost(42)
        score -= (staleProjectsCount * 7).coerceAtMost(21)
        if (loadMinutesToday > 240) {
            score -= ((loadMinutesToday - 240) / 20).coerceAtMost(18)
        }
        if (unassignedCount >= 4) {
            score -= ((unassignedCount - 3) * 3).coerceAtMost(12)
        }
        if (pendingCount > 25) {
            score -= ((pendingCount - 25) / 2).coerceAtMost(10)
        }
        return score.coerceIn(18, 100)
    }

    private fun severityRank(severity: GuidanceSeverity): Int = when (severity) {
        GuidanceSeverity.CRITICAL -> 0
        GuidanceSeverity.OPTIMAL -> 1
        GuidanceSeverity.HIGH -> 2
        GuidanceSeverity.INFO -> 3
    }

    private fun endOfDayMillis(nowMillis: Long, timeZone: TimeZone): Long =
        Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

    private fun formatHm(millis: Long, timeZone: TimeZone): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return String.format(
            Locale.getDefault(),
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }
}
