package com.example

import com.example.model.DefaultMessData
import com.example.model.MealType
import com.example.model.MessTimerEngine
import com.example.model.SlotPhase
import com.example.model.formatCountdownHms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessTimerEngineTest {

    @Test
    fun `during breakfast shows live remaining time to end and next lunch countdown`() {
        // 8:00 AM = 28800 seconds
        val snapshot = MessTimerEngine.compute(
            nowSec = 8 * 3600L,
            todayDayId = "monday",
            timings = DefaultMessData.defaultTimings,
            weeklyMenu = DefaultMessData.weeklyMenu
        )

        assertTrue(snapshot.isLiveNow)
        assertEquals(MealType.BREAKFAST, snapshot.primaryMeal)
        assertEquals(3600L, snapshot.remainingSeconds) // 1h until 9:00 AM
        assertEquals("01:00:00", formatCountdownHms(snapshot.remainingSeconds))
        assertEquals(MealType.LUNCH, snapshot.secondaryMeal)
        assertEquals(4 * 3600L, snapshot.secondaryCountdownSeconds) // 4h until 12:00 PM
        assertEquals(SlotPhase.LIVE, snapshot.slotStatuses.first { it.mealType == MealType.BREAKFAST }.phase)
        assertEquals(SlotPhase.UPCOMING, snapshot.slotStatuses.first { it.mealType == MealType.LUNCH }.phase)
    }

    @Test
    fun `between lunch and tea shows upcoming tea countdown`() {
        // 3:00 PM = 15 * 3600 seconds
        val snapshot = MessTimerEngine.compute(
            nowSec = 15 * 3600L,
            todayDayId = "wednesday",
            timings = DefaultMessData.defaultTimings,
            weeklyMenu = DefaultMessData.weeklyMenu
        )

        assertFalse(snapshot.isLiveNow)
        assertEquals(MealType.TEA, snapshot.primaryMeal)
        assertEquals(3600L, snapshot.remainingSeconds) // 1h until 4:00 PM
        assertFalse(snapshot.startsTomorrow)
        assertEquals(SlotPhase.COMPLETED, snapshot.slotStatuses.first { it.mealType == MealType.BREAKFAST }.phase)
        assertEquals(SlotPhase.COMPLETED, snapshot.slotStatuses.first { it.mealType == MealType.LUNCH }.phase)
    }

    @Test
    fun `after dinner counts down across midnight to tomorrow breakfast`() {
        // 10:00 PM = 22 * 3600 seconds
        val snapshot = MessTimerEngine.compute(
            nowSec = 22 * 3600L,
            todayDayId = "sunday",
            timings = DefaultMessData.defaultTimings,
            weeklyMenu = DefaultMessData.weeklyMenu
        )

        assertFalse(snapshot.isLiveNow)
        assertTrue(snapshot.startsTomorrow)
        assertEquals(MealType.BREAKFAST, snapshot.primaryMeal)
        assertEquals(9 * 3600L, snapshot.remainingSeconds) // 2h to midnight + 7h to 7:00 AM
        assertEquals("Shabudana Khichadi + Dahi", snapshot.primaryMenuText) // Monday's breakfast
    }
}
