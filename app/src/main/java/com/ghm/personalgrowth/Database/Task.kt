// File: app/src/main/java/com/ghm/personalgrowth/Database/Task.kt
package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val startTime: Date?,
    val endTime: Date?,
    val alertEnabled: Boolean,
    val selectedDate: Date?,
    val reminderTime: Date?,  // New field for reminder time
    val reminderDuration: Long, // New field for reminder duration (in minutes)
    val reminderType: String?, // New field for reminder type (Text or Voice)
    val isCompleted: Boolean = false
)
