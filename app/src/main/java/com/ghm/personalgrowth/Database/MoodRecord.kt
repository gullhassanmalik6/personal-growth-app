package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "mood_records")
data class MoodRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateString: String,
    val mood: String, // Happy, Sad, Anxious, Energetic, Calm, etc.
    val note: String?,
    val timestamp: Date
)

