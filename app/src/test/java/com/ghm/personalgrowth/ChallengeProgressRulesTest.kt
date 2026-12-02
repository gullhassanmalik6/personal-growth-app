package com.ghm.personalgrowth

import com.ghm.personalgrowth.Database.ChallengeCheckIn
import com.ghm.personalgrowth.Database.ChallengeStatus
import com.ghm.personalgrowth.challenges.ChallengeProgressRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeProgressRulesTest {

    // ---- progress ----

    @Test
    fun progressPercentIsRoundedDownAndClamped() {
        assertEquals(0, ChallengeProgressRules.progressPercent(0, 30))
        assertEquals(33, ChallengeProgressRules.progressPercent(10, 30))
        assertEquals(100, ChallengeProgressRules.progressPercent(30, 30))
        assertEquals(100, ChallengeProgressRules.progressPercent(45, 30))
        assertEquals(0, ChallengeProgressRules.progressPercent(-3, 30))
    }

    @Test
    fun progressPercentHandlesZeroDuration() {
        assertEquals(0, ChallengeProgressRules.progressPercent(5, 0))
    }

    // ---- dates ----

    @Test
    fun endDateIsInclusive() {
        assertEquals("2026-12-07", ChallengeProgressRules.endDateFrom("2026-12-01", 7))
        assertEquals("2026-12-01", ChallengeProgressRules.endDateFrom("2026-12-01", 1))
    }

    @Test
    fun endDateCrossesMonthYearAndLeapDay() {
        assertEquals("2027-01-09", ChallengeProgressRules.endDateFrom("2026-12-11", 30))
        assertEquals("2028-02-29", ChallengeProgressRules.endDateFrom("2028-02-01", 29))
        assertEquals("2027-02-28", ChallengeProgressRules.endDateFrom("2027-02-01", 28))
    }

    @Test
    fun endDateTreatsNonPositiveDurationAsOneDay() {
        assertEquals("2026-12-01", ChallengeProgressRules.endDateFrom("2026-12-01", 0))
    }

    @Test
    fun currentDayCountsFromOne() {
        assertEquals(1, ChallengeProgressRules.currentDay("2026-12-01", "2026-12-01"))
        assertEquals(5, ChallengeProgressRules.currentDay("2026-12-01", "2026-12-05"))
        assertEquals(0, ChallengeProgressRules.currentDay("2026-12-05", "2026-12-01"))
    }

    @Test
    fun currentDayCanBeCappedAtDuration() {
        assertEquals(7, ChallengeProgressRules.currentDay("2026-12-01", "2026-12-20", 7))
        assertEquals(3, ChallengeProgressRules.currentDay("2026-12-01", "2026-12-03", 7))
    }

    @Test
    fun daysRemainingIncludesToday() {
        assertEquals(7, ChallengeProgressRules.daysRemaining("2026-12-07", "2026-12-01"))
        assertEquals(1, ChallengeProgressRules.daysRemaining("2026-12-07", "2026-12-07"))
        assertEquals(0, ChallengeProgressRules.daysRemaining("2026-12-07", "2026-12-08"))
    }

    @Test
    fun daysAcrossDstChangeStayWholeDays() {
        // 2026-03-29 is a European DST change; arithmetic is done in UTC so it must not drift.
        assertEquals(2, ChallengeProgressRules.daysBetween("2026-03-28", "2026-03-30"))
        assertEquals("2026-03-30", ChallengeProgressRules.addDays("2026-03-28", 2))
    }

    @Test
    fun invalidDatesDoNotCrash() {
        assertNull(ChallengeProgressRules.daysBetween("nope", "2026-12-01"))
        assertEquals(0, ChallengeProgressRules.currentDay("nope", "2026-12-01"))
        assertEquals(0, ChallengeProgressRules.daysRemaining("nope", "2026-12-01"))
        assertFalse(ChallengeProgressRules.isWithinWindow("nope", "2026-12-07", "2026-12-01"))
    }

    @Test
    fun windowAndExpiry() {
        assertTrue(ChallengeProgressRules.isWithinWindow("2026-12-01", "2026-12-07", "2026-12-01"))
        assertTrue(ChallengeProgressRules.isWithinWindow("2026-12-01", "2026-12-07", "2026-12-07"))
        assertFalse(ChallengeProgressRules.isWithinWindow("2026-12-01", "2026-12-07", "2026-12-08"))
        assertFalse(ChallengeProgressRules.isWithinWindow("2026-12-01", "2026-12-07", "2026-11-30"))
        assertFalse(ChallengeProgressRules.isPastEnd("2026-12-07", "2026-12-07"))
        assertTrue(ChallengeProgressRules.isPastEnd("2026-12-07", "2026-12-08"))
    }

    // ---- streak ----

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val done = listOf("2026-12-01", "2026-12-02", "2026-12-03")
        assertEquals(3, ChallengeProgressRules.currentStreak(done, "2026-12-03"))
    }

    @Test
    fun streakSurvivesUntilTodayIsOver() {
        val done = listOf("2026-12-01", "2026-12-02")
        assertEquals(2, ChallengeProgressRules.currentStreak(done, "2026-12-03"))
    }

    @Test
    fun streakBreaksAfterMissedDay() {
        val done = listOf("2026-12-01", "2026-12-02")
        assertEquals(0, ChallengeProgressRules.currentStreak(done, "2026-12-04"))
    }

    @Test
    fun streakStopsAtGap() {
        val done = listOf("2026-12-01", "2026-12-03", "2026-12-04")
        assertEquals(2, ChallengeProgressRules.currentStreak(done, "2026-12-04"))
    }

    @Test
    fun streakIgnoresMissedAnswersAndDuplicates() {
        val checkIns = listOf(
            checkIn("2026-12-01", true),
            checkIn("2026-12-02", false),
            checkIn("2026-12-03", true),
            checkIn("2026-12-03", true)
        )
        assertEquals(1, ChallengeProgressRules.currentStreak(checkIns, "2026-12-03"))
        assertEquals(2, ChallengeProgressRules.completedDates(checkIns).size)
    }

    @Test
    fun bestStreakFindsLongestRun() {
        val done = listOf("2026-12-01", "2026-12-02", "2026-12-04", "2026-12-05", "2026-12-06")
        assertEquals(3, ChallengeProgressRules.bestStreak(done))
        assertEquals(0, ChallengeProgressRules.bestStreak(emptyList()))
    }

    // ---- check-in rules / duplicate day ----

    @Test
    fun canCheckInOnlyWhenActiveAndInsideWindow() {
        val s = "2026-12-01"
        val e = "2026-12-07"
        assertTrue(ChallengeProgressRules.canCheckInToday(ChallengeStatus.ACTIVE, s, e, "2026-12-03"))
        assertFalse(ChallengeProgressRules.canCheckInToday(ChallengeStatus.PAUSED, s, e, "2026-12-03"))
        assertFalse(ChallengeProgressRules.canCheckInToday(ChallengeStatus.COMPLETED, s, e, "2026-12-03"))
        assertFalse(ChallengeProgressRules.canCheckInToday(ChallengeStatus.ABANDONED, s, e, "2026-12-03"))
        assertFalse(ChallengeProgressRules.canCheckInToday(ChallengeStatus.ACTIVE, s, e, "2026-12-08"))
        assertFalse(ChallengeProgressRules.canCheckInToday(ChallengeStatus.ACTIVE, s, e, "2026-11-30"))
    }

    @Test
    fun detectsDuplicateDay() {
        val existing = listOf("2026-12-01", "2026-12-02")
        assertTrue(ChallengeProgressRules.hasCheckIn(existing, "2026-12-02"))
        assertFalse(ChallengeProgressRules.hasCheckIn(existing, "2026-12-03"))
    }

    @Test
    fun todayStringHasIsoShape() {
        assertTrue(ChallengeProgressRules.todayString().matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }

    private fun checkIn(date: String, completed: Boolean) = ChallengeCheckIn(
        userChallengeId = 1L,
        dateString = date,
        completed = completed
    )
}
