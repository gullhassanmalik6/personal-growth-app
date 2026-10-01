package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // Singleton pattern
    val age: Int,
    val gender: String, // "Male", "Female", "Other"
    val heightFeet: Int,
    val heightInches: Int,
    val weight: Double,
    val activityLevel: String, // Activity level description
    val bmr: Double? = null, // Basal Metabolic Rate
    val tdee: Double? = null, // Total Daily Energy Expenditure
    val dailyCalories: Double? = null,
    val proteinTarget: Double? = null,
    val carbsTarget: Double? = null,
    val fatTarget: Double? = null
)

