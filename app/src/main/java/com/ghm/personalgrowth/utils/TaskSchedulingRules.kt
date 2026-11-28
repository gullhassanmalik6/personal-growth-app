package com.ghm.personalgrowth.utils

import com.ghm.personalgrowth.Database.Task
import java.util.Calendar
import java.util.Date

/**
 * Pure helpers for linking Tasks onto the Timetable without duplicating rows.
 */
object TaskSchedulingRules {

    data class Interval(val startMinute: Int, val endMinute: Int)

    fun dayKey(date: Date): String {
        val cal = Calendar.getInstance().apply { time = date }
        return dayKey(cal)
    }

    fun dayKey(cal: Calendar): String {
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(year, month, day)
    }

    fun minutesOf(date: Date?): Int? {
        if (date == null) return null
        val cal = Calendar.getInstance().apply { time = date }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun isScheduled(task: Task): Boolean {
        if (!task.onTimetable) return false
        if (task.selectedDate == null) return false
        val start = minutesOf(task.startTime) ?: return false
        val end = minutesOf(task.endTime) ?: return false
        return end > start
    }

    fun overlaps(aStart: Int, aEnd: Int, bStart: Int, bEnd: Int): Boolean {
        val left = aStart.coerceAtMost(aEnd)
        val right = aEnd.coerceAtLeast(aStart + 1)
        val otherLeft = bStart.coerceAtMost(bEnd)
        val otherRight = bEnd.coerceAtLeast(bStart + 1)
        return left < otherRight && otherLeft < right
    }

    fun hasConflict(
        dayKey: String,
        startMinute: Int,
        endMinute: Int,
        eventIntervals: List<Interval>,
        scheduledTasks: List<Task>,
        ignoreTaskId: Int = 0
    ): Boolean {
        if (eventIntervals.any { overlaps(startMinute, endMinute, it.startMinute, it.endMinute) }) {
            return true
        }
        return scheduledTasks.any { task ->
            if (task.id == ignoreTaskId || !isScheduled(task)) return@any false
            if (dayKey(task.selectedDate!!) != dayKey) return@any false
            val start = minutesOf(task.startTime) ?: return@any false
            val end = minutesOf(task.endTime) ?: return@any false
            overlaps(startMinute, endMinute, start, end)
        }
    }

    fun suggestSlots(
        dayKey: String,
        durationMinutes: Int,
        dayStartMinute: Int,
        dayEndMinute: Int,
        eventIntervals: List<Interval>,
        scheduledTasks: List<Task>,
        ignoreTaskId: Int = 0,
        stepMinutes: Int = 30,
        limit: Int = 6
    ): List<Interval> {
        val duration = durationMinutes.coerceAtLeast(15)
        val suggestions = mutableListOf<Interval>()
        var cursor = dayStartMinute
        while (cursor + duration <= dayEndMinute && suggestions.size < limit) {
            val end = cursor + duration
            if (!hasConflict(dayKey, cursor, end, eventIntervals, scheduledTasks, ignoreTaskId)) {
                suggestions += Interval(cursor, end)
            }
            cursor += stepMinutes
        }
        return suggestions
    }

    fun combine(dayKey: String, minuteOfDay: Int): Date? {
        val parts = dayKey.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, ((minuteOfDay / 60) % 24 + 24) % 24)
            set(Calendar.MINUTE, ((minuteOfDay % 60) + 60) % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }
}
