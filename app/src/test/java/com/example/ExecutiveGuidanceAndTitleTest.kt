package com.example

import com.example.ai.ExecutiveGuidanceEngine
import com.example.ai.GeminiIdeaClassifier
import com.example.calendar.GoogleCalendarEvent
import com.example.data.model.BioEnergyLevel
import com.example.data.model.GuidanceActionType
import com.example.data.model.GuidanceSeverity
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.ProjectCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExecutiveGuidanceAndTitleTest {

    private val tz: TimeZone = TimeZone.getTimeZone("UTC")

    private fun timeAt(day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun ensureCompleteTitle_recoversTrailingEllipsisAndPrefixCut() {
        val fullInput = "Diseñar la estrategia completa de lanzamiento del producto con métricas de retención, campaña inicial y seguimiento semanal"
        val withEllipsis = "Diseñar la estrategia completa de lanzamiento del producto..."
        assertEquals(fullInput, GeminiIdeaClassifier.ensureCompleteTitle(withEllipsis, fullInput))

        val prefixClipped = "Diseñar la estrategia completa de lanzamiento del producto con métricas"
        assertEquals(fullInput, GeminiIdeaClassifier.ensureCompleteTitle(prefixClipped, fullInput))

        val overCompressed = "Estrategia de lanzamiento"
        assertEquals(fullInput, GeminiIdeaClassifier.ensureCompleteTitle(overCompressed, fullInput))
    }

    @Test
    fun ensureCompleteTitle_preservesFullLongAiTitleWhenUnclipped() {
        val raw = "revisar indicadores y optimizar estrategia para mercado de futuros nasdaq durante apertura de nueva york"
        val polished = "Revisar indicadores y optimizar estrategia para el mercado de futuros Nasdaq durante la apertura de Nueva York"
        assertEquals(polished, GeminiIdeaClassifier.ensureCompleteTitle(polished, raw))
    }

    @Test
    fun findNextFreeGap_detectsOpenWindowBetweenCalendarEvents() {
        val now = timeAt(22, 10, 0)
        val events = listOf(
            GoogleCalendarEvent("1", "p", "Trabajo", "Reunión 1", "", "", "", timeAt(22, 10, 45), timeAt(22, 11, 30), false),
            GoogleCalendarEvent("2", "p", "Trabajo", "Reunión 2", "", "", "", timeAt(22, 12, 0), timeAt(22, 13, 0), false)
        )
        val gap = ExecutiveGuidanceEngine.findNextFreeGap(events, now, tz)
        assertNotNull(gap)
        assertEquals(45, gap!!.durationMinutes)
        assertEquals(timeAt(22, 10, 0), gap.startMillis)
        assertEquals(timeAt(22, 10, 45), gap.endMillis)
    }

    @Test
    fun findNextFreeGap_returnsNullWhenAllDayOrPastWorkEnd() {
        val late = timeAt(22, 20, 30)
        val events = listOf(
            GoogleCalendarEvent("1", "p", "Trabajo", "All Day", "", "", "", timeAt(22, 0, 0), timeAt(23, 0, 0), true)
        )
        assertNull(ExecutiveGuidanceEngine.findNextFreeGap(events, late, tz))
    }

    @Test
    fun evaluate_surfacesOverdueStaleAndBreakdownSignalsAutomatically() {
        val now = timeAt(22, 10, 0)
        val overdueIdea = IdeaItem(
            id = "overdue_1",
            title = "Enviar propuesta comercial detallada para cierre de trimestre",
            rawText = "Enviar propuesta",
            priorityLevel = PriorityLevel.URGENT.raw,
            priorityScore = 95,
            estimatedMinutes = 30,
            dueAtMillis = timeAt(21, 18, 0)
        )
        val bigTask = IdeaItem(
            id = "big_1",
            title = "Arquitectar módulo de reportes automáticos con KPIs semanales",
            rawText = "Arquitectar módulo",
            priorityLevel = PriorityLevel.HIGH.raw,
            priorityScore = 82,
            estimatedMinutes = 60,
            subtasks = emptyList()
        )
        val staleProj = ProjectAnalyticsItem(
            project = ProjectCategory(id = "proj_1", name = "Expansión"),
            totalIdeas = 3,
            completedIdeas = 1,
            pendingIdeas = 2,
            totalMinutes = 40,
            daysSinceActivity = 10,
            isAbandoned = true
        )

        val brief = ExecutiveGuidanceEngine.evaluate(
            ideas = listOf(overdueIdea, bigTask),
            projectBreakdown = listOf(staleProj),
            calendarEvents = emptyList(),
            energy = BioEnergyLevel.HIGH,
            nowMillis = now,
            timeZone = tz
        )

        assertTrue(brief.healthScore < 100)
        assertEquals(1, brief.overdueCount)
        assertEquals(1, brief.staleProjectsCount)
        assertEquals(GuidanceSeverity.CRITICAL, brief.signals.first().severity)
        assertTrue(brief.signals.any { it.actionType == GuidanceActionType.BREAKDOWN_IDEA })
        assertTrue(brief.signals.any { it.actionType == GuidanceActionType.OPEN_PROJECT })
    }
}
