package com.ghm.personalgrowth.challenges

import com.ghm.personalgrowth.Database.ChallengeCheckIn
import com.ghm.personalgrowth.Database.ChallengeStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure date/progress helpers for challenges. Dates are `yyyy-MM-dd` strings and
 * `endDate` is inclusive (a 7-day challenge starting on the 1st ends on the 7th).
 */
object ChallengeProgressRules {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    private fun formatter() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }

    /** Today in the device time zone, as `yyyy-MM-dd`. */
    fun todayString(now: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)

    private fun parseDay(date: String): Long? = try {
        formatter().parse(date)?.time
    } catch (_: Exception) {
        null
    }

    /** Whole days from [from] to [to] (negative if [to] is earlier). Null if unparsable. */
    fun daysBetween(from: String, to: String): Int? {
        val a = parseDay(from) ?: return null
        val b = parseDay(to) ?: return null
        return Math.round((b - a).toDouble() / DAY_MS).toInt()
    }

    fun addDays(date: String, days: Int): String {
        val base = parseDay(date) ?: return date
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US)
        cal.timeInMillis = base
        cal.add(Calendar.DAY_OF_YEAR, days)
        return formatter().format(cal.time)
    }

    /** Inclusive last day for a challenge of [durationDays] starting on [start]. */
    fun endDateFrom(start: String, durationDays: Int): String =
        addDays(start, (durationDays.coerceAtLeast(1)) - 1)

    /** Completed check-ins as 0..100 of the total duration. */
    fun progressPercent(checkInsCompleted: Int, durationDays: Int): Int {
        if (durationDays <= 0) return 0
        val percent = checkInsCompleted.coerceAtLeast(0) * 100 / durationDays
        return percent.coerceIn(0, 100)
    }

    /** 1-based day number of the challenge on [today]; 0 if it has not started yet. */
    fun currentDay(startDate: String, today: String): Int {
        val diff = daysBetween(startDate, today) ?: return 0
        return if (diff < 0) 0 else diff + 1
    }

    /** Same as [currentDay] but never above [durationDays]. */
    fun currentDay(startDate: String, today: String, durationDays: Int): Int =
        currentDay(startDate, today).coerceAtMost(durationDays.coerceAtLeast(0))

    /** Days left including today; 0 once [endDate] has passed. */
    fun daysRemaining(endDate: String, today: String): Int {
        val diff = daysBetween(today, endDate) ?: return 0
        return (diff + 1).coerceAtLeast(0)
    }

    fun isWithinWindow(startDate: String, endDate: String, date: String): Boolean {
        val fromStart = daysBetween(startDate, date) ?: return false
        val toEnd = daysBetween(date, endDate) ?: return false
        return fromStart >= 0 && toEnd >= 0
    }

    fun isPastEnd(endDate: String, today: String): Boolean {
        val diff = daysBetween(endDate, today) ?: return false
        return diff > 0
    }

    /** A check-in is allowed only for active challenges, within their date window. */
    fun canCheckInToday(status: String, startDate: String, endDate: String, today: String): Boolean =
        status == ChallengeStatus.ACTIVE && isWithinWindow(startDate, endDate, today)

    /** True when [date] already has an entry (the unique index would collide). */
    fun hasCheckIn(existingDates: Collection<String>, date: String): Boolean =
        existingDates.contains(date)

    /** Distinct completed dates, ignoring duplicates and "no" answers. */
    fun completedDates(checkIns: List<ChallengeCheckIn>): Set<String> =
        checkIns.filter { it.completed }.map { it.dateString }.toSet()

    /**
     * Consecutive completed days ending today. If today is not done yet the streak is
     * measured up to yesterday so it is not shown as broken before the day is over.
     */
    fun currentStreak(completedDates: Collection<String>, today: String): Int {
        val done = completedDates.toSet()
        var cursor = if (done.contains(today)) today else addDays(today, -1)
        var streak = 0
        while (done.contains(cursor)) {
            streak++
            cursor = addDays(cursor, -1)
        }
        return streak
    }

    fun currentStreak(checkIns: List<ChallengeCheckIn>, today: String): Int =
        currentStreak(completedDates(checkIns), today)

    /** Longest run of consecutive completed days. */
    fun bestStreak(completedDates: Collection<String>): Int {
        val sorted = completedDates.toSet().sorted()
        var best = 0
        var run = 0
        var previous: String? = null
        for (date in sorted) {
            run = if (previous != null && addDays(previous, 1) == date) run + 1 else 1
            if (run > best) best = run
            previous = date
        }
        return best
    }
}
