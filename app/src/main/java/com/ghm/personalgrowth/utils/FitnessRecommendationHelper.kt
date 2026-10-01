package com.ghm.personalgrowth.utils

import com.ghm.personalgrowth.Database.UserProfile
import com.ghm.personalgrowth.api.OpenAIRetrofitInstance
import com.ghm.personalgrowth.model.VisionMessage
import com.ghm.personalgrowth.model.OpenAIRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FitnessRecommendationHelper {
    
    suspend fun getPersonalizedMacros(
        profile: UserProfile,
        bmi: Double
    ): MacroRecommendation = withContext(Dispatchers.IO) {
        try {
            val prompt = buildFitnessPrompt(profile, bmi)
            val messages = listOf(
                VisionMessage("system", "You are a professional fitness and nutrition expert. Provide concise, actionable advice."),
                VisionMessage("user", prompt)
            )
            
            val request = OpenAIRequest(
                model = "gpt-3.5-turbo",
                messages = messages,
                temperature = 0.7
            )
            
            val response = com.ghm.personalgrowth.api.OpenAIRetrofitInstance.openAIService.getCompletion(request)
            val aiResponse = response.choices.firstOrNull()?.message?.content as? String ?: ""
            
            parseAIResponse(aiResponse, profile)
        } catch (e: Exception) {
            // Fallback to calculated values if API fails
            generateFallbackRecommendations(profile, bmi)
        }
    }
    
    private fun buildFitnessPrompt(profile: UserProfile, bmi: Double): String {
        return """
            User Profile:
            - Age: ${profile.age}
            - Gender: ${profile.gender}
            - Height: ${profile.heightFeet}'${profile.heightInches}"
            - Weight: ${profile.weight} kg
            - Activity Level: ${profile.activityLevel}
            - Current BMI: ${String.format("%.2f", bmi)}
            
            Please provide:
            1. Daily calorie target (calories)
            2. Protein target (grams) - specify reason
            3. Carbs target (grams) - specify reason
            4. Fat target (grams) - specify reason
            5. Brief advice based on BMI category
            
            Format your response EXACTLY as:
            CALORIES: [number]
            PROTEIN: [number] - [reason]
            CARBS: [number] - [reason]
            FAT: [number] - [reason]
            ADVICE: [your recommendation]
        """.trimIndent()
    }
    
    private fun parseAIResponse(response: String, profile: UserProfile): MacroRecommendation {
        var calories = 2000.0
        var protein = 120.0
        var carbs = 250.0
        var fat = 65.0
        var advice = "Maintain a balanced diet with regular exercise."
        
        val lines = response.lines()
        for (line in lines) {
            when {
                line.startsWith("CALORIES:") -> calories = extractNumber(line) ?: calories
                line.startsWith("PROTEIN:") -> protein = extractNumber(line) ?: protein
                line.startsWith("CARBS:") -> carbs = extractNumber(line) ?: carbs
                line.startsWith("FAT:") -> fat = extractNumber(line) ?: fat
                line.startsWith("ADVICE:") -> advice = line.substringAfter(":").trim()
            }
        }
        
        return MacroRecommendation(calories, protein, carbs, fat, advice)
    }
    
    private fun extractNumber(line: String): Double? {
        return try {
            val numberStr = line.substringAfter(":").trim().split(" ").first().toDouble()
            numberStr
        } catch (e: Exception) {
            null
        }
    }
    
    private fun generateFallbackRecommendations(profile: UserProfile, bmi: Double): MacroRecommendation {
        // Calculate BMR using Mifflin-St Jeor Equation
        val heightInCm = (profile.heightFeet * 12 + profile.heightInches) * 2.54
        val bmr = when (profile.gender.lowercase()) {
            "male" -> (10 * profile.weight + 6.25 * heightInCm - 5 * profile.age + 5)
            else -> (10 * profile.weight + 6.25 * heightInCm - 5 * profile.age - 161)
        }
        
        // Calculate TDEE based on activity level
        val activityMultiplier = when (profile.activityLevel) {
            "Sedentary" -> 1.2
            "Lightly active" -> 1.375
            "Moderately active" -> 1.55
            "Very active" -> 1.725
            "Super active" -> 1.9
            else -> 1.2
        }
        
        val tdee = bmr * activityMultiplier
        
        // Calculate macros (40% carbs, 30% protein, 30% fat)
        val calories = tdee
        val protein = (calories * 0.3 / 4) // 4 calories per gram
        val carbs = (calories * 0.4 / 4) // 4 calories per gram
        val fat = (calories * 0.3 / 9) // 9 calories per gram
        
        val advice = when {
            bmi < 18.5 -> "Underweight - Focus on nutrient-dense foods to gain weight healthily."
            bmi < 25 -> "Normal weight - Maintain your current healthy lifestyle."
            bmi < 30 -> "Overweight - Consider creating a moderate calorie deficit."
            else -> "Obese - Consult with a healthcare provider for a structured plan."
        }
        
        return MacroRecommendation(calories, protein, carbs, fat, advice)
    }
}

data class MacroRecommendation(
    val dailyCalories: Double,
    val proteinTarget: Double,
    val carbsTarget: Double,
    val fatTarget: Double,
    val advice: String
)

