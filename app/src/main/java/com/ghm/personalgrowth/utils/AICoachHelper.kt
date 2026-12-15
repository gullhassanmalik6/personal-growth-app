package com.ghm.personalgrowth.utils

import com.ghm.personalgrowth.Database.*
import com.ghm.personalgrowth.api.OpenAIRetrofitInstance
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.model.VisionMessage
import com.ghm.personalgrowth.model.OpenAIRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AICoachHelper {

    private const val AI_UNAVAILABLE =
        "AI Coach is unavailable in this build. An OpenAI API key has not been configured."

    private fun requireApiKey(): String? =
        if (ApiConfig.hasOpenAiKey()) null else AI_UNAVAILABLE
    
    /**
     * Get personalized workout recommendations based on user profile
     */
    suspend fun getWorkoutRecommendations(
        userProfile: UserProfile,
        fitnessLevel: String = "intermediate" // beginner, intermediate, advanced
    ): String {
        return withContext(Dispatchers.IO) {
            requireApiKey()?.let { return@withContext it }
            try {
                val prompt = """
                    As a professional fitness coach, create a personalized workout plan for this user:
                    
                    User Profile:
                    - Age: ${userProfile.age}
                    - Gender: ${userProfile.gender}
                    - Weight: ${userProfile.weight}kg
                    - Height: ${userProfile.heightFeet}'${userProfile.heightInches}"
                    - Activity Level: ${userProfile.activityLevel}
                    - Fitness Level: $fitnessLevel
                    
                    Provide:
                    1. Recommended weekly workout schedule (3-5 days)
                    2. Best exercises for their fitness level
                    3. Duration and intensity guidelines
                    4. Safety tips and precautions
                    
                    Keep it concise, actionable, and motivating!
                """.trimIndent()
                
                val request = OpenAIRequest(
                    model = "gpt-4o-mini",
                    messages = listOf(
                        VisionMessage("system", "You are an expert fitness coach providing personalized workout advice."),
                        VisionMessage("user", prompt)
                    ),
                    temperature = 0.7
                )
                
                val response = OpenAIRetrofitInstance.openAIService.getCompletion(request)
                response.choices.firstOrNull()?.message?.content as? String 
                    ?: "Unable to generate recommendations at this time."
                
            } catch (e: Exception) {
                e.printStackTrace()
                getFallbackWorkoutRecommendation(userProfile.activityLevel)
            }
        }
    }
    
    /**
     * Get personalized meal plan recommendations
     */
    suspend fun getMealPlanRecommendations(
        userProfile: UserProfile,
        dailyCalorieTarget: Double,
        proteinTarget: Double,
        carbsTarget: Double,
        fatTarget: Double,
        dietaryPreferences: String = "none" // vegetarian, vegan, keto, etc.
    ): String {
        return withContext(Dispatchers.IO) {
            requireApiKey()?.let { return@withContext it }
            try {
                val prompt = """
                    As a professional nutritionist, create a personalized daily meal plan:
                    
                    Nutritional Goals:
                    - Daily Calories: ${dailyCalorieTarget.toInt()} kcal
                    - Protein: ${proteinTarget.toInt()}g
                    - Carbs: ${carbsTarget.toInt()}g
                    - Fat: ${fatTarget.toInt()}g
                    - Dietary Preferences: $dietaryPreferences
                    
                    User Info:
                    - Age: ${userProfile.age}, Gender: ${userProfile.gender}
                    - Activity: ${userProfile.activityLevel}
                    
                    Provide:
                    1. Breakfast (with calories and macros)
                    2. Lunch (with calories and macros)
                    3. Dinner (with calories and macros)
                    4. 2 Snack options
                    5. Hydration reminders
                    
                    Make it practical, delicious, and easy to prepare!
                """.trimIndent()
                
                val request = OpenAIRequest(
                    model = "gpt-4o-mini",
                    messages = listOf(
                        VisionMessage("system", "You are an expert nutritionist creating personalized meal plans."),
                        VisionMessage("user", prompt)
                    ),
                    temperature = 0.7
                )
                
                val response = OpenAIRetrofitInstance.openAIService.getCompletion(request)
                response.choices.firstOrNull()?.message?.content as? String 
                    ?: "Unable to generate meal plan at this time."
                
            } catch (e: Exception) {
                e.printStackTrace()
                getFallbackMealPlan(dailyCalorieTarget)
            }
        }
    }
    
    /**
     * Get motivational coaching message based on progress
     */
    suspend fun getMotivationalCoaching(
        daysTracked: Int,
        goalsAchieved: Int,
        currentStreak: Int,
        challenges: String = ""
    ): String {
        return withContext(Dispatchers.IO) {
            requireApiKey()?.let { return@withContext it }
            try {
                val prompt = """
                    As a motivational fitness coach, provide an encouraging message for this user:
                    
                    Progress (only known values are listed):
                    ${if (daysTracked > 0) "- Days tracked: $daysTracked" else ""}
                    ${if (goalsAchieved > 0) "- Habits with an active streak: $goalsAchieved" else ""}
                    ${if (currentStreak > 0) "- Current streak: $currentStreak days" else "- Just getting started"}
                    ${if (challenges.isNotBlank()) "- Challenges: $challenges" else ""}
                    
                    Provide:
                    1. Recognition of their achievements
                    2. Motivation to keep going
                    3. One actionable tip for today
                    
                    Keep it positive, personal, and under 100 words!
                """.trimIndent()
                
                val request = OpenAIRequest(
                    model = "gpt-4o-mini",
                    messages = listOf(
                        VisionMessage("system", "You are an enthusiastic fitness coach providing daily motivation."),
                        VisionMessage("user", prompt)
                    ),
                    temperature = 0.9 // Higher temperature for more creative/varied responses
                )
                
                val response = OpenAIRetrofitInstance.openAIService.getCompletion(request)
                response.choices.firstOrNull()?.message?.content as? String 
                    ?: getRandomMotivationalMessage()
                
            } catch (e: Exception) {
                e.printStackTrace()
                getRandomMotivationalMessage()
            }
        }
    }
    
    /**
     * Analyze weekly progress and provide insights
     */
    suspend fun analyzeWeeklyProgress(
        avgCalories: Double,
        avgProtein: Double,
        workoutDays: Int,
        avgSleep: Double,
        weightChange: Double
    ): String {
        return withContext(Dispatchers.IO) {
            requireApiKey()?.let { return@withContext it }
            try {
                val prompt = """
                    As a fitness analyst, provide insights on this week's progress:
                    
                    Weekly Stats:
                    - Average daily calories: ${avgCalories.toInt()} kcal
                    - Average protein: ${avgProtein.toInt()}g
                    - Workout days: $workoutDays
                    - Average sleep: ${String.format("%.1f", avgSleep)}h
                    - Weight change: ${String.format("%+.1f", weightChange)}kg
                    
                    Provide:
                    1. Overall assessment (1-2 sentences)
                    2. What's going well
                    3. Areas for improvement
                    4. One specific recommendation for next week
                    
                    Be honest but encouraging. Keep it under 150 words.
                """.trimIndent()
                
                val request = OpenAIRequest(
                    model = "gpt-4o-mini",
                    messages = listOf(
                        VisionMessage("system", "You are a data-driven fitness analyst providing weekly progress insights."),
                        VisionMessage("user", prompt)
                    ),
                    temperature = 0.7
                )
                
                val response = OpenAIRetrofitInstance.openAIService.getCompletion(request)
                response.choices.firstOrNull()?.message?.content as? String 
                    ?: "Keep up the great work! Consistency is key to achieving your fitness goals."
                
            } catch (e: Exception) {
                e.printStackTrace()
                "Keep tracking your progress! The more data you log, the better insights I can provide."
            }
        }
    }
    
    /**
     * Get exercise form tips
     */
    suspend fun getExerciseTips(exerciseName: String): String {
        return withContext(Dispatchers.IO) {
            requireApiKey()?.let { return@withContext it }
            try {
                val prompt = """
                    As a certified personal trainer, provide proper form tips for: $exerciseName
                    
                    Include:
                    1. Starting position
                    2. Movement execution
                    3. Common mistakes to avoid
                    4. Safety tips
                    5. Recommended sets/reps for beginners
                    
                    Keep it clear and concise (under 200 words).
                """.trimIndent()
                
                val request = OpenAIRequest(
                    model = "gpt-4o-mini",
                    messages = listOf(
                        VisionMessage("system", "You are a certified personal trainer providing exercise guidance."),
                        VisionMessage("user", prompt)
                    ),
                    temperature = 0.5
                )
                
                val response = OpenAIRetrofitInstance.openAIService.getCompletion(request)
                response.choices.firstOrNull()?.message?.content as? String 
                    ?: "Always maintain proper form and start with lighter weights. Consult a trainer if unsure."
                
            } catch (e: Exception) {
                e.printStackTrace()
                "Remember to maintain proper form, start light, and progress gradually. Consider consulting a trainer."
            }
        }
    }
    
    // Fallback recommendations
    private fun getFallbackWorkoutRecommendation(activityLevel: String): String {
        return when (activityLevel) {
            "Sedentary" -> """
                **Beginner Workout Plan:**
                
                Start with 3 days/week:
                - Walking: 20-30 minutes
                - Bodyweight exercises: 2 sets of 10 reps (squats, push-ups, lunges)
                - Stretching: 10 minutes
                
                Gradually increase intensity as you build endurance!
            """.trimIndent()
            
            "Lightly active", "Moderately active" -> """
                **Intermediate Workout Plan:**
                
                4 days/week:
                - Day 1 & 3: Strength training (upper/lower split)
                - Day 2 & 4: Cardio (30 minutes) + core work
                - Rest days: Active recovery (walking, yoga)
                
                Focus on progressive overload!
            """.trimIndent()
            
            else -> """
                **Advanced Workout Plan:**
                
                5-6 days/week:
                - 3 days strength training (push/pull/legs)
                - 2 days HIIT or cardio
                - 1 day active recovery
                
                Listen to your body and prioritize recovery!
            """.trimIndent()
        }
    }
    
    private fun getFallbackMealPlan(calories: Double): String {
        return """
            **Sample Meal Plan (${calories.toInt()} calories):**
            
            🌅 Breakfast (${(calories * 0.25).toInt()} cal):
            - Oatmeal with berries and nuts
            - Greek yogurt
            - Green tea
            
            🍽️ Lunch (${(calories * 0.35).toInt()} cal):
            - Grilled chicken with quinoa
            - Mixed vegetables
            - Side salad
            
            🌙 Dinner (${(calories * 0.30).toInt()} cal):
            - Baked fish or tofu
            - Sweet potato
            - Steamed broccoli
            
            🍎 Snacks (${(calories * 0.10).toInt()} cal):
            - Apple with almond butter
            - Protein shake
            
            💧 Don't forget: 8 glasses of water!
        """.trimIndent()
    }
    
    private fun getRandomMotivationalMessage(): String {
        val messages = listOf(
            "🌟 You're doing amazing! Every small step counts toward your bigger goals. Keep pushing!",
            "💪 Consistency beats perfection! You're building healthy habits that will last a lifetime.",
            "🔥 Your dedication is inspiring! Remember why you started and keep that fire burning.",
            "🎯 Focus on progress, not perfection. You're getting stronger every single day!",
            "⭐ Believe in yourself! You've got this, and I'm here to support your journey.",
            "🚀 Small daily improvements lead to stunning results over time. Stay consistent!",
            "💎 You are capable of amazing things! Trust the process and enjoy the journey.",
            "🌈 Every workout is a victory! Celebrate your effort and commitment today!"
        )
        return messages.random()
    }
}

