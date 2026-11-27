package com.ghm.personalgrowth.utils

import java.util.Calendar

/**
 * A one-off block belongs to a single calendar date.
 * A weekly block belongs to a weekday and appears on that weekday until the user turns repeat off.
 */
object TimetableWeeks {

    fun occursOn(repeatsWeekly: Boolean, anchorDayKey: String, dateKey: String): Boolean {
        if (!repeatsWeekly) return anchorDayKey == dateKey
        val anchor = parse(anchorDayKey) ?: return false
        val date = parse(dateKey) ?: return false
        return anchor.get(Calendar.DAY_OF_WEEK) == date.get(Calendar.DAY_OF_WEEK)
    }

    fun nextOccurrenceKey(
        repeatsWeekly: Boolean,
        anchorDayKey: String,
        startMinute: Int,
        todayKey: String,
        nowMinute: Int
    ): String? {
        if (!repeatsWeekly) {
            val laterToday = anchorDayKey == todayKey && startMinute >= nowMinute
            return if (anchorDayKey > todayKey || laterToday) anchorDayKey else null
        }
        val anchor = parse(anchorDayKey) ?: return null
        val cursor = parse(todayKey) ?: return null
        val target = anchor.get(Calendar.DAY_OF_WEEK)
        repeat(8) {
            if (cursor.get(Calendar.DAY_OF_WEEK) == target) {
                val key = format(cursor)
                val laterToday = key == todayKey && startMinute >= nowMinute
                if (key > todayKey || laterToday) return key
            }
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }
        return null
    }

    /** Next start alarm after [nowMillis], or null if none remains. */
    fun nextFireMillis(
        repeatsWeekly: Boolean,
        anchorDayKey: String,
        startMinute: Int,
        nowMillis: Long
    ): Long? {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayKey = format(now)
        val nowMinute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val key = nextOccurrenceKey(
            repeatsWeekly = repeatsWeekly,
            anchorDayKey = anchorDayKey,
            startMinute = startMinute,
            todayKey = todayKey,
            nowMinute = nowMinute
        ) ?: return null
        val trigger = millisAt(key, startMinute) ?: return null
        if (trigger > nowMillis) return trigger
        if (!repeatsWeekly) return null
        val tomorrow = parse(todayKey) ?: return null
        tomorrow.add(Calendar.DAY_OF_YEAR, 1)
        val nextKey = nextOccurrenceKey(
            repeatsWeekly = true,
            anchorDayKey = anchorDayKey,
            startMinute = startMinute,
            todayKey = format(tomorrow),
            nowMinute = 0
        ) ?: return null
        val next = millisAt(nextKey, startMinute) ?: return null
        return next.takeIf { it > nowMillis }
    }

    private fun millisAt(dayKey: String, startMinute: Int): Long? {
        val day = parse(dayKey) ?: return null
        val hour = ((startMinute / 60) % 24 + 24) % 24
        val minute = ((startMinute % 60) + 60) % 60
        day.set(Calendar.HOUR_OF_DAY, hour)
        day.set(Calendar.MINUTE, minute)
        day.set(Calendar.SECOND, 0)
        day.set(Calendar.MILLISECOND, 0)
        return day.timeInMillis
    }

    private fun parse(key: String): Calendar? {
        val parts = key.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
    }

    private fun format(day: Calendar): String {
        val year = day.get(Calendar.YEAR)
        val month = day.get(Calendar.MONTH) + 1
        val date = day.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(year, month, date)
    }
}
