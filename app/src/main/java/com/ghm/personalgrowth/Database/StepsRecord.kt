package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "steps_records")
data class StepsRecord(
    @PrimaryKey
    val dateString: String, // Format: "YYYY-MM-DD"
    val steps: Int,
    val calories: Double?,
    val distance: Double?, // in kilometers
    val activeMinutes: Int?
)

