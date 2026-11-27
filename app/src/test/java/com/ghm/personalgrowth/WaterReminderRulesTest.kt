package com.ghm.personalgrowth

import com.ghm.personalgrowth.utils.WaterReminderRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaterReminderRulesTest {

    @Test
    fun progressRatioClampsToUnitInterval() {
        assertEquals(0f, WaterReminderRules.progressRatio(0.0, 2000.0), 0.001f)
        assertEquals(0.5f, WaterReminderRules.progressRatio(1000.0, 2000.0), 0.001f)
        assertEquals(1f, WaterReminderRules.progressRatio(5000.0, 2000.0), 0.001f)
        assertEquals(0f, WaterReminderRules.progressRatio(100.0, 0.0), 0.001f)
    }

    @Test
    fun progressPercentMatchesRatio() {
        assertEquals(0, WaterReminderRules.progressPercent(0.0, 2500.0))
        assertEquals(40, WaterReminderRules.progressPercent(1000.0, 2500.0))
        assertEquals(100, WaterReminderRules.progressPercent(3000.0, 2500.0))
    }

    @Test
    fun nextReminderUsesIntervalInsideWindow() {
        val start = 1_000_000L
        val end = 2_000_000L
        val now = 1_500_000L
        assertEquals(
            now + 120 * 60_000L,
            WaterReminderRules.nextReminderAtMillis(true, now, start, end, 120)
        )
    }

    @Test
    fun nextReminderBeforeWindowReturnsStart() {
        val start = 1_000_000L
        val end = 2_000_000L
        assertEquals(
            start,
            WaterReminderRules.nextReminderAtMillis(true, start - 1, start, end, 60)
        )
    }

    @Test
    fun nextReminderAfterWindowRollsToNextDayStart() {
        val start = 1_000_000L
        val end = 2_000_000L
        assertEquals(
            start + 24L * 60L * 60L * 1000L,
            WaterReminderRules.nextReminderAtMillis(true, end + 1, start, end, 60)
        )
    }

    @Test
    fun disabledOrInvalidIntervalYieldsNull() {
        assertNull(WaterReminderRules.nextReminderAtMillis(false, 1L, 0L, 10L, 30))
        assertNull(WaterReminderRules.nextReminderAtMillis(true, 1L, 0L, 10L, 0))
    }
}
