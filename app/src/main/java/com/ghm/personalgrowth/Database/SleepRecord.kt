package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "sleep_records")
data class SleepRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateString: String,
    val sleepHours: Double,
    val sleepQuality: Int, // 1-10 scale
    val bedTime: String?,
    val wakeTime: String?,
    val timestamp: Date
)

