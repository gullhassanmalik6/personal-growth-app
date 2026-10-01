package com.ghm.personalgrowth.model

data class FoodRecognitionResult(
    val foodName: String,
    val servingSize: String,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val confidence: String // "high", "medium", or "low"
)

