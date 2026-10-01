// TimeTable.kt
package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "timetable")
data class TimeTable(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val startTime: String,
    val day: String, // e.g., "Monday", "Tuesday", etc.
    val rowIndex: Int, // New field
    val color: Int,
    val notificationsEnabled: Boolean = false
)