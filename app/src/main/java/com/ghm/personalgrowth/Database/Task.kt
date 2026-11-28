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
    val reminderTime: Date?,
    val reminderDuration: Long,
    val reminderType: String?,
    val isCompleted: Boolean = false,
    val category: String = CATEGORY_PRODUCTIVITY,
    /** When true, this task also appears on the Timetable for [selectedDate]/[startTime]–[endTime]. */
    val onTimetable: Boolean = false
) {
    companion object {
        const val CATEGORY_PRODUCTIVITY = "productivity"
        const val CATEGORY_HEALTH = "health"
        const val CATEGORY_NUTRITION = "nutrition"
        const val CATEGORY_WELLNESS = "wellness"
        const val CATEGORY_HABITS = "habits"

        val ALL_CATEGORIES = listOf(
            CATEGORY_PRODUCTIVITY,
            CATEGORY_HEALTH,
            CATEGORY_NUTRITION,
            CATEGORY_WELLNESS,
            CATEGORY_HABITS
        )
    }
}
