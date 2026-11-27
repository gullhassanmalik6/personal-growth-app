package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.*
import com.ghm.personalgrowth.utils.FitnessRecommendationHelper
import com.ghm.personalgrowth.utils.MacroRecommendation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class FitnessViewModel(private val database: FitnessDatabase) : ViewModel() {
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
    // User Profile
    private val _userProfile = MutableLiveData<UserProfile?>()
    val userProfile: LiveData<UserProfile?> = _userProfile
    
    // BMI
    private val _bmiValue = MutableLiveData<Double>()
    val bmiValue: LiveData<Double> = _bmiValue
    
    private val _bmiCategory = MutableLiveData<String>()
    val bmiCategory: LiveData<String> = _bmiCategory
    
    private val _bmiRecommendation = MutableLiveData<String>()
    val bmiRecommendation: LiveData<String> = _bmiRecommendation
    
    // Today's Nutrition
    private val _todayNutrition = MutableLiveData<List<DailyNutrition>>()
    val todayNutrition: LiveData<List<DailyNutrition>> = _todayNutrition
    
    private val _totalCalories = MutableLiveData<Double>()
    val totalCalories: LiveData<Double> = _totalCalories
    
    private val _totalProtein = MutableLiveData<Double>()
    val totalProtein: LiveData<Double> = _totalProtein
    
    private val _totalCarbs = MutableLiveData<Double>()
    val totalCarbs: LiveData<Double> = _totalCarbs
    
    private val _totalFat = MutableLiveData<Double>()
    val totalFat: LiveData<Double> = _totalFat
    
    // Macro Progress
    private val _proteinProgress = MutableLiveData<Int>()
    val proteinProgress: LiveData<Int> = _proteinProgress
    
    private val _carbsProgress = MutableLiveData<Int>()
    val carbsProgress: LiveData<Int> = _carbsProgress
    
    private val _fatProgress = MutableLiveData<Int>()
    val fatProgress: LiveData<Int> = _fatProgress
    
    private val _calorieProgress = MutableLiveData<Int>()
    val calorieProgress: LiveData<Int> = _calorieProgress
    
    // Nutrition History
    private val _nutritionHistory = MutableLiveData<List<DailyNutrition>>()
    val nutritionHistory: LiveData<List<DailyNutrition>> = _nutritionHistory
    
    // BMI History
    private val _bmiHistory = MutableLiveData<List<BMIRecord>>()
    val bmiHistory: LiveData<List<BMIRecord>> = _bmiHistory

    private val _workouts = MutableLiveData<List<Workout>>()
    val workouts: LiveData<List<Workout>> = _workouts

    private val _todayLoggedCalories = MutableLiveData<Double>()
    val todayLoggedCalories: LiveData<Double> = _todayLoggedCalories
    
    init {
        loadUserProfile()
    }
    
    fun loadUserProfile() {
        viewModelScope.launch {
            val profile = withContext(Dispatchers.IO) {
                database.fitnessDao().getUserProfile()
            }
            _userProfile.value = profile
            if (profile != null) {
                loadTodaysNutrition()
                loadBMIRecords()
            }
        }
    }
    
    fun calculateAndSaveBMI(age: Int, gender: String, feet: Int, inches: Int, weight: Double, activityLevel: String) {
        viewModelScope.launch {
            val heightInMeters = (feet * 0.3048) + (inches * 0.0254)
            val bmi = weight / (heightInMeters * heightInMeters)
            
            _bmiValue.value = bmi
            _bmiCategory.value = getBMICategory(bmi)
            _bmiRecommendation.value = getBMIRecommendation(bmi)
            
            // Save BMI record
            val currentDate = Date()
            val category = getBMICategory(bmi)
            val bmiRecord = BMIRecord(
                bmiValue = bmi,
                weight = weight,
                date = currentDate,
                dateString = dateFormat.format(currentDate),
                category = category
            )
            
            withContext(Dispatchers.IO) {
                database.fitnessDao().insertBMIRecord(bmiRecord)
            }
            
            // Update or create user profile
            updateOrCreateUserProfile(age, gender, feet, inches, weight, activityLevel, bmi)
            
            loadBMIRecords()
        }
    }
    
    private suspend fun updateOrCreateUserProfile(age: Int, gender: String, feet: Int, inches: Int, weight: Double, activityLevel: String, bmi: Double) {
        val existingProfile = database.fitnessDao().getUserProfile()
        val updatedProfile = existingProfile?.copy(
            age = age,
            gender = gender,
            heightFeet = feet,
            heightInches = inches,
            weight = weight,
            activityLevel = activityLevel
        ) ?: UserProfile(
            age = age,
            gender = gender,
            heightFeet = feet,
            heightInches = inches,
            weight = weight,
            activityLevel = activityLevel
        )
        
        // Get AI recommendations
        val recommendations = FitnessRecommendationHelper.getPersonalizedMacros(updatedProfile, bmi)
        
        val profileWithMacros = updatedProfile.copy(
            dailyCalories = recommendations.dailyCalories,
            proteinTarget = recommendations.proteinTarget,
            carbsTarget = recommendations.carbsTarget,
            fatTarget = recommendations.fatTarget,
            bmr = null, // Can be calculated if needed
            tdee = recommendations.dailyCalories
        )
        
        withContext(Dispatchers.IO) {
            database.fitnessDao().insertUserProfile(profileWithMacros)
        }
        
        _userProfile.value = profileWithMacros
    }
    
    fun addNutritionEntry(
        mealType: String,
        foodName: String,
        quantity: Double,
        calories: Double,
        protein: Double,
        carbs: Double,
        fat: Double
    ) {
        viewModelScope.launch {
            val currentDate = Date()
            val dateString = dateFormat.format(currentDate)
            
            val nutrition = DailyNutrition(
                dateString = dateString,
                mealType = mealType,
                foodName = foodName,
                quantity = quantity,
                calories = calories,
                protein = protein,
                carbs = carbs,
                fat = fat,
                timestamp = currentDate
            )
            
            withContext(Dispatchers.IO) {
                database.fitnessDao().insertDailyNutrition(nutrition)
            }
            
            loadTodaysNutrition()
        }
    }
    
    fun loadTodaysNutrition() {
        viewModelScope.launch {
            val dateString = dateFormat.format(Date())
            
            val nutritionList = withContext(Dispatchers.IO) {
                database.fitnessDao().getDailyNutritionForDate(dateString)
            }
            
            _todayNutrition.value = nutritionList
            
            val totals = calculateTotals(nutritionList)
            _totalCalories.value = totals["calories"] ?: 0.0
            _totalProtein.value = totals["protein"] ?: 0.0
            _totalCarbs.value = totals["carbs"] ?: 0.0
            _totalFat.value = totals["fat"] ?: 0.0
            
            updateProgress(totals)
        }
    }
    
    private fun calculateTotals(nutritionList: List<DailyNutrition>): Map<String, Double> {
        return mapOf(
            "calories" to nutritionList.sumOf { it.calories },
            "protein" to nutritionList.sumOf { it.protein },
            "carbs" to nutritionList.sumOf { it.carbs },
            "fat" to nutritionList.sumOf { it.fat }
        )
    }
    
    private fun updateProgress(totals: Map<String, Double>) {
        val profile = _userProfile.value ?: return
        
        val calorieTarget = profile.dailyCalories ?: 2000.0
        val proteinTarget = profile.proteinTarget ?: 150.0
        val carbsTarget = profile.carbsTarget ?: 250.0
        val fatTarget = profile.fatTarget ?: 65.0
        
        _calorieProgress.value = ((totals["calories"] ?: 0.0) / calorieTarget * 100).toInt().coerceIn(0, 100)
        _proteinProgress.value = ((totals["protein"] ?: 0.0) / proteinTarget * 100).toInt().coerceIn(0, 100)
        _carbsProgress.value = ((totals["carbs"] ?: 0.0) / carbsTarget * 100).toInt().coerceIn(0, 100)
        _fatProgress.value = ((totals["fat"] ?: 0.0) / fatTarget * 100).toInt().coerceIn(0, 100)
    }
    
    fun loadNutritionHistory(days: Int = 7) {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -days)
            val startDate = dateFormat.format(calendar.time)
            
            val history = withContext(Dispatchers.IO) {
                database.fitnessDao().getDailyNutritionForDate(startDate)
            }
            
            _nutritionHistory.value = history
        }
    }
    
    fun loadBMIRecords() {
        viewModelScope.launch {
            val records = withContext(Dispatchers.IO) {
                database.fitnessDao().getAllBMIRecords()
            }
            _bmiHistory.value = records.take(30) // Limit to 30 most recent
        }
    }
    
    fun deleteNutritionEntry(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.fitnessDao().deleteDailyNutrition(id)
            }
            loadTodaysNutrition()
        }
    }

    fun loadWorkouts(limit: Int = 60) {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                database.fitnessDao().getAllWorkouts(limit)
            }
            _workouts.value = loaded
            val calories = withContext(Dispatchers.IO) {
                database.fitnessDao().getTotalCaloriesForDate(dateFormat.format(Date())) ?: 0.0
            }
            _todayLoggedCalories.value = calories
        }
    }

    fun addWorkout(
        workoutType: String,
        exerciseName: String,
        duration: Int,
        sets: Int?,
        reps: Int?,
        distance: Double?,
        caloriesBurned: Int?,
        notes: String?
    ) {
        viewModelScope.launch {
            val now = Date()
            withContext(Dispatchers.IO) {
                database.fitnessDao().insertWorkout(
                    Workout(
                        workoutType = workoutType,
                        exerciseName = exerciseName,
                        durationMinutes = duration,
                        sets = sets,
                        reps = reps,
                        distanceKm = distance,
                        caloriesBurned = caloriesBurned,
                        notes = notes,
                        date = now,
                        dateString = dateFormat.format(now)
                    )
                )
            }
            loadWorkouts()
        }
    }

    fun deleteWorkout(workout: Workout) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.fitnessDao().deleteWorkout(workout)
            }
            loadWorkouts()
        }
    }

    fun updateProfileBasics(
        age: Int,
        gender: String,
        heightCm: Int,
        weightKg: Double,
        activityLevel: String
    ) {
        val totalInches = (heightCm / 2.54).toInt().coerceAtLeast(12)
        val feet = totalInches / 12
        val inches = totalInches % 12
        calculateAndSaveBMI(age, gender, feet, inches, weightKg, activityLevel)
    }
    
    private fun getBMICategory(bmi: Double): String {
        return when {
            bmi < 18.5 -> "Underweight"
            bmi < 25 -> "Normal"
            bmi < 30 -> "Overweight"
            else -> "Obese"
        }
    }
    
    private fun getBMIRecommendation(bmi: Double): String {
        return when {
            bmi < 18.5 -> "Consider a balanced diet with higher calorie intake."
            bmi < 25 -> "Maintain a balanced diet and regular exercise."
            bmi < 30 -> "Include more physical activity and a balanced diet."
            else -> "Consult a healthcare provider for personalized guidance."
        }
    }
}

