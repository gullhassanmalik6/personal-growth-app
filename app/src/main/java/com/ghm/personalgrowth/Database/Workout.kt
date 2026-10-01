package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val workoutType: String, // Strength, Cardio, Yoga, Flexibility, Sports
    val exerciseName: String, // Name of the exercise/activity
    val durationMinutes: Int, // Duration in minutes
    val sets: Int?, // For strength training
    val reps: Int?, // For strength training
    val distanceKm: Double?, // For cardio
    val caloriesBurned: Int?, // Estimated calories burned
    val notes: String?, // Optional notes
    val date: Date,
    val dateString: String // Format: yyyy-MM-dd
)

