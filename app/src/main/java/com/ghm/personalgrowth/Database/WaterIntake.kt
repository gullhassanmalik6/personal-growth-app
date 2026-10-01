package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "water_intake")
data class WaterIntake(
    @PrimaryKey(autoGenerate = true) 
    val id: Long = 0,
    val amount: Double, // in milliliters
    val timestamp: Date,
    val dateString: String // Format: "YYYY-MM-DD" for easy querying
)

