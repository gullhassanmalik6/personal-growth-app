package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_intake_settings")
data class WaterIntakeSettings(
    @PrimaryKey 
    val id: Int = 1, // Singleton pattern - only one row
    val dailyGoal: Double, // in milliliters
    val startTime: String, // e.g., "08:00"
    val endTime: String, // e.g., "22:00"
    val intervalMinutes: Int, // e.g., 120 (2 hours)
    val enabled: Boolean
)

