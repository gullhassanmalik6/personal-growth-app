package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "timetable")
data class TimeTable(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val startMinute: Int = 0,
    val endMinute: Int = 0,
    val dayKey: String = "",
    val category: String = "study",
    val note: String = "",
    val done: Boolean = false,
    val repeatsWeekly: Boolean = false,
    val doneOn: String = "",
    val color: Int = 0,
    val notificationsEnabled: Boolean = false,
    // Legacy columns kept for older readers during migration windows
    val startTime: String = "",
    val day: String = "",
    val rowIndex: Int = 0
)
