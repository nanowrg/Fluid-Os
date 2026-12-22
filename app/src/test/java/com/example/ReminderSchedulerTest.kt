package com.example

import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderSchedulerTest {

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
    fun nextAutoSlot_beforeEightAm_returnsTodayEightAm() {
        assertEquals(timeAt(22, 8, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 0, 0), tz))
        assertEquals(timeAt(22, 8, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 7, 59), tz))
    }

    @Test
    fun nextAutoSlot_betweenEightAmAndThreePm_returnsTodayThreePm() {
        assertEquals(timeAt(22, 15, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 8, 0), tz))
        assertEquals(timeAt(22, 15, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 10, 30), tz))
        assertEquals(timeAt(22, 15, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 14, 59), tz))
    }

    @Test
    fun nextAutoSlot_atOrAfterThreePm_returnsTomorrowEightAm() {
        assertEquals(timeAt(23, 8, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 15, 0), tz))
        assertEquals(timeAt(23, 8, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 18, 45), tz))
        assertEquals(timeAt(23, 8, 0), ReminderScheduler.computeNextAutoSlotMillis(timeAt(22, 23, 59), tz))
    }

    @Test
    fun autoDigestSlotId_distinguishesMorningAndAfternoon() {
        assertEquals(ReminderScheduler.AUTO_DIGEST_MORNING_ID, ReminderScheduler.autoDigestSlotId(timeAt(22, 8, 0), tz))
        assertEquals(ReminderScheduler.AUTO_DIGEST_AFTERNOON_ID, ReminderScheduler.autoDigestSlotId(timeAt(22, 15, 0), tz))
    }

    @Test
    fun deliveryWindow_blocksHourlySpamOutsideEightAndThree() {
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 7, 59), tz))
        assertTrue(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 8, 0), tz))
        assertTrue(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 8, 25), tz))
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 9, 0), tz))
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 11, 0), tz))
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 13, 0), tz))
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 14, 59), tz))
        assertTrue(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 15, 0), tz))
        assertTrue(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 16, 15), tz))
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 16, 16), tz))
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 22, 0), tz))
        assertFalse(ReminderScheduler.isWithinAutoDeliveryWindow(timeAt(22, 2, 0), tz))
    }

    @Test
    fun digestContent_preservesFullLongAiTitles() {
        val longTitle = "Investigar arquitectura modular para sincronizar indicadores de trading con alertas automáticas y métricas detalladas en tiempo real"
        val (title, body) = ReminderScheduler.buildAutoDigestContent(listOf(longTitle), timeAt(22, 8, 0), tz)
        assertEquals("1 idea pendiente · 8:00 AM", title)
        assertTrue(body.contains(longTitle))
    }
}
