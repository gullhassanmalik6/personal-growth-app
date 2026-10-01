package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String, // e.g., "Meditation", "Morning Walk"
    val icon: String?, // emoji or icon name
    val targetFrequency: Int, // times per week
    val currentStreak: Int,
    val bestStreak: Int,
    val lastCompletedDate: Date?
)

@Entity(tableName = "habit_logs")
data class HabitLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val habitId: Long,
    val dateString: String,
    val isCompleted: Boolean,
    val note: String?,
    val timestamp: Date
)

