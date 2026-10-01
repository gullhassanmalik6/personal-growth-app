package com.ghm.personalgrowth.model

import com.ghm.personalgrowth.Database.TimeTable

data class TimetableEvent(
    val id: Long = 0L,
    val title: String,
    val startTime: String,
    val day: String,
    val rowIndex: Int, // New field to track row
    val color: Int,
    val notificationsEnabled: Boolean = false
)

fun TimetableEvent.toTimeTableEntity(): TimeTable {
    return TimeTable(
        id = id,
        title = title,
        startTime = startTime,
        day = day,
        rowIndex = rowIndex,
        color = color,
        notificationsEnabled = notificationsEnabled
    )
}

fun TimeTable.toTimetableEvent(): TimetableEvent {
    return TimetableEvent(
        id = id,
        title = title,
        startTime = startTime,
        day = day,
        rowIndex = rowIndex,
        color = color,
        notificationsEnabled = notificationsEnabled
    )
}