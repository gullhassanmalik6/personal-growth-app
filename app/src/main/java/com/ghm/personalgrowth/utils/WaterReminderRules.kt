package com.ghm.personalgrowth.utils

/**
 * Pure helpers for water progress / reminder timing (unit-testable).
 */
object WaterReminderRules {
    fun progressRatio(totalMl: Double, goalMl: Double): Float {
        if (goalMl <= 0.0) return 0f
        return (totalMl / goalMl).toFloat().coerceIn(0f, 1f)
    }

    fun progressPercent(totalMl: Double, goalMl: Double): Int =
        (progressRatio(totalMl, goalMl) * 100f).toInt().coerceIn(0, 100)

    /**
     * Returns epoch millis for the next reminder, or null when reminders are off.
     */
    fun nextReminderAtMillis(
        enabled: Boolean,
        nowMillis: Long,
        windowStartMillis: Long,
        windowEndMillis: Long,
        intervalMinutes: Int
    ): Long? {
        if (!enabled || intervalMinutes <= 0) return null
        if (nowMillis in windowStartMillis..windowEndMillis) {
            return nowMillis + intervalMinutes * 60_000L
        }
        if (nowMillis < windowStartMillis) return windowStartMillis
        return windowStartMillis + 24L * 60L * 60L * 1000L
    }
}
