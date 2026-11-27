package com.ghm.personalgrowth

import com.ghm.personalgrowth.utils.TimetableWeeks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableWeeksTest {
    @Test
    fun oneOffStaysOnItsDate() {
        assertTrue(TimetableWeeks.occursOn(false, "2026-11-30", "2026-11-30"))
        assertFalse(TimetableWeeks.occursOn(false, "2026-11-30", "2026-12-07"))
    }

    @Test
    fun weeklyBlockShowsOnThatWeekdayUntilTurnedOff() {
        assertTrue(TimetableWeeks.occursOn(true, "2026-11-30", "2026-11-30"))
        assertTrue(TimetableWeeks.occursOn(true, "2026-11-30", "2026-12-07"))
        assertFalse(TimetableWeeks.occursOn(true, "2026-11-30", "2026-12-01"))
    }

    @Test
    fun nextWeeklyOccurrenceSkipsAFinishedSlotToday() {
        assertEquals(
            "2026-12-07",
            TimetableWeeks.nextOccurrenceKey(
                repeatsWeekly = true,
                anchorDayKey = "2026-11-30",
                startMinute = 9 * 60,
                todayKey = "2026-11-30",
                nowMinute = 10 * 60
            )
        )
        assertEquals(
            "2026-11-30",
            TimetableWeeks.nextOccurrenceKey(
                repeatsWeekly = true,
                anchorDayKey = "2026-11-30",
                startMinute = 15 * 60,
                todayKey = "2026-11-30",
                nowMinute = 10 * 60
            )
        )
        assertNull(
            TimetableWeeks.nextOccurrenceKey(
                repeatsWeekly = false,
                anchorDayKey = "2026-11-30",
                startMinute = 9 * 60,
                todayKey = "2026-12-01",
                nowMinute = 0
            )
        )
    }

    @Test
    fun nextFireMillisSkipsPastOneOff() {
        val afterStart = millis("2026-11-30", 10 * 60)
        assertNull(
            TimetableWeeks.nextFireMillis(
                repeatsWeekly = false,
                anchorDayKey = "2026-11-30",
                startMinute = 9 * 60,
                nowMillis = afterStart
            )
        )
    }

    @Test
    fun nextFireMillisWeeklyJumpsToNextMonday() {
        val afterMondayStart = millis("2026-11-30", 10 * 60)
        val nextMondayNine = millis("2026-12-07", 9 * 60)
        assertEquals(
            nextMondayNine,
            TimetableWeeks.nextFireMillis(
                repeatsWeekly = true,
                anchorDayKey = "2026-11-30",
                startMinute = 9 * 60,
                nowMillis = afterMondayStart
            )
        )
    }

    @Test
    fun nextFireMillisUsesUpcomingStartToday() {
        val morning = millis("2026-11-30", 8 * 60)
        val nine = millis("2026-11-30", 9 * 60)
        assertEquals(
            nine,
            TimetableWeeks.nextFireMillis(
                repeatsWeekly = false,
                anchorDayKey = "2026-11-30",
                startMinute = 9 * 60,
                nowMillis = morning
            )
        )
    }

    private fun millis(dayKey: String, startMinute: Int): Long {
        val parts = dayKey.split("-").map { it.toInt() }
        val cal = java.util.Calendar.getInstance().apply {
            clear()
            set(java.util.Calendar.YEAR, parts[0])
            set(java.util.Calendar.MONTH, parts[1] - 1)
            set(java.util.Calendar.DAY_OF_MONTH, parts[2])
            set(java.util.Calendar.HOUR_OF_DAY, startMinute / 60)
            set(java.util.Calendar.MINUTE, startMinute % 60)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
