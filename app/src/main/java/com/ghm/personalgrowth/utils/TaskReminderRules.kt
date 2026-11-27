package com.ghm.personalgrowth.utils

/**
 * Pure rules for task reminders. Alarm request codes stay stable across renames
 * because they use the Room id, not the task name.
 */
object TaskReminderRules {
    const val EXTRA_TASK_ID = "taskId"
    const val EXTRA_TASK_NAME = "taskName"
    const val EXTRA_REMINDER_TYPE = "reminderType"
    const val EXTRA_REMINDER_DURATION_MS = "reminderDuration"

    fun alarmRequestCode(taskId: Int): Int = taskId

    /** Request code used by builds that scheduled from the task name. */
    fun legacyRequestCode(taskName: String): Int = taskName.hashCode()

    fun notificationId(taskId: Int): Int = taskId

    fun shouldSchedule(
        alertEnabled: Boolean,
        isCompleted: Boolean,
        reminderAtMillis: Long?,
        nowMillis: Long
    ): Boolean {
        if (!alertEnabled || isCompleted) return false
        val at = reminderAtMillis ?: return false
        return at > nowMillis
    }

    /** The task row stores duration in minutes. The service expects milliseconds. */
    fun durationMillis(durationMinutes: Long): Long = durationMinutes.coerceAtLeast(0L) * 60_000L
}
