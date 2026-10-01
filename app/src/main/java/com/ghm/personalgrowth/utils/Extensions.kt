package com.ghm.personalgrowth.utils

import com.ghm.personalgrowth.Database.TimeTable
import com.ghm.personalgrowth.model.TimetableEvent
import java.text.SimpleDateFormat
import java.util.*

// Convert TimeTable to TimetableEvent
fun TimeTable.toTimetableEvent(): TimetableEvent {
    return TimetableEvent(
        id = this.id,
        title = this.title,
        startTime = this.startTime,
        day = this.day,
        rowIndex = this.rowIndex,
        color = this.color,
        notificationsEnabled = this.notificationsEnabled
    )
}

// Convert TimetableEvent to TimeTable
fun TimetableEvent.toTimeTableEntity(): TimeTable {
    return TimeTable(
        id = this.id,
        title = this.title,
        startTime = this.startTime,
        day = this.day,
        rowIndex = this.rowIndex,
        color = this.color,
        notificationsEnabled = this.notificationsEnabled
    )
}

// Get current week dates
fun getCurrentWeekDates(): WeekData {
    val calendar = Calendar.getInstance()
    calendar.firstDayOfWeek = Calendar.MONDAY
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

    val dates = mutableListOf<String>()
    // Make sure this format matches what's shown in your day spinner
    val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    for (i in 0 until 7) {
        dates.add(dateFormat.format(calendar.time))
        calendar.add(Calendar.DATE, 1)
    }

    val startDate = dates.first()
    val endDate = dates.last()
    val rangeString = "$startDate - $endDate"

    return WeekData(dates, startDate, rangeString)
}

data class WeekData(
    val dates: List<String>,
    val startDate: String,
    val rangeString: String
)