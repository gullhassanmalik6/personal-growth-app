package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "daily_nutrition")
data class DailyNutrition(
    @PrimaryKey(autoGenerate = true) 
    val id: Long = 0,
    val dateString: String, // Format: "YYYY-MM-DD"
    val mealType: String, // "Breakfast", "Lunch", "Dinner", "Snack"
    val foodName: String,
    val quantity: Double,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val timestamp: Date
)

