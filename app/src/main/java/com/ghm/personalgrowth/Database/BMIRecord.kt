package com.ghm.personalgrowth.Database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "bmi_records")
data class BMIRecord(
    @PrimaryKey(autoGenerate = true) 
    val id: Long = 0,
    val bmiValue: Double,
    val weight: Double,
    val date: Date,
    val dateString: String, // Format: "YYYY-MM-DD"
    val category: String // "Underweight", "Normal", "Overweight", "Obese"
)

