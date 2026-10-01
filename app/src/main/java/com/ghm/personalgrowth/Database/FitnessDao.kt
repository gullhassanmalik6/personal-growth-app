package com.ghm.personalgrowth.Database

import androidx.room.*
import java.util.Date

@Dao
interface FitnessDao {
    // User Profile
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(userProfile: UserProfile)

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUserProfile(): UserProfile?

    // Daily Nutrition
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyNutrition(dailyNutrition: DailyNutrition)

    @Query("SELECT * FROM daily_nutrition WHERE dateString = :date")
    suspend fun getDailyNutritionForDate(date: String): List<DailyNutrition>

    @Query("SELECT SUM(calories) FROM daily_nutrition WHERE dateString = :date")
    suspend fun getTotalCaloriesForDate(date: String): Double?

    @Query("SELECT SUM(protein) FROM daily_nutrition WHERE dateString = :date")
    suspend fun getTotalProteinForDate(date: String): Double?

    @Query("SELECT SUM(carbs) FROM daily_nutrition WHERE dateString = :date")
    suspend fun getTotalCarbsForDate(date: String): Double?

    @Query("SELECT SUM(fat) FROM daily_nutrition WHERE dateString = :date")
    suspend fun getTotalFatForDate(date: String): Double?

    @Query("DELETE FROM daily_nutrition WHERE id = :id")
    suspend fun deleteDailyNutrition(id: Long)

    // BMI Records
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBMIRecord(bmiRecord: BMIRecord)

    @Query("SELECT * FROM bmi_records ORDER BY date DESC")
    suspend fun getAllBMIRecords(): List<BMIRecord>

    // Sleep Records
    @Insert
    suspend fun insertSleepRecord(record: SleepRecord): Long
    
    @Query("SELECT * FROM sleep_records WHERE dateString = :date")
    suspend fun getSleepByDate(date: String): SleepRecord?
    
    @Query("SELECT * FROM sleep_records WHERE dateString >= :startDate ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getSleepHistory(startDate: String, limit: Int = 30): List<SleepRecord>

    // Mood Records
    @Insert
    suspend fun insertMoodRecord(record: MoodRecord): Long
    
    @Query("SELECT * FROM mood_records WHERE dateString = :date ORDER BY timestamp DESC")
    suspend fun getMoodByDate(date: String): List<MoodRecord>
    
    @Query("SELECT * FROM mood_records WHERE dateString >= :startDate ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getMoodHistory(startDate: String, limit: Int = 30): List<MoodRecord>

    // Habits
    @Insert
    suspend fun insertHabit(habit: Habit): Long
    
    @Query("SELECT * FROM habits ORDER BY name ASC")
    suspend fun getAllHabits(): List<Habit>
    
    @Update
    suspend fun updateHabit(habit: Habit)
    
    @Delete
    suspend fun deleteHabit(habit: Habit)

    // Habit Logs
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLog(log: HabitLog): Long
    
    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateString = :date")
    suspend fun getLogByHabitAndDate(habitId: Long, date: String): HabitLog?
    
    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getHabitLogs(habitId: Long, limit: Int = 30): List<HabitLog>

    // Workouts
    @Insert
    suspend fun insertWorkout(workout: Workout): Long
    
    @Query("SELECT * FROM workouts WHERE dateString = :date ORDER BY date DESC")
    suspend fun getWorkoutByDate(date: String): List<Workout>
    
    @Query("SELECT * FROM workouts ORDER BY date DESC LIMIT :limit")
    suspend fun getAllWorkouts(limit: Int = 30): List<Workout>
    
    @Query("SELECT * FROM workouts WHERE dateString >= :startDate AND dateString <= :endDate ORDER BY date DESC")
    suspend fun getWorkoutsInRange(startDate: String, endDate: String): List<Workout>

    @Delete
    suspend fun deleteWorkout(workout: Workout)

    // Steps Records
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStepsRecord(record: StepsRecord)
    
    @Query("SELECT * FROM steps_records WHERE dateString = :date")
    suspend fun getStepsByDate(date: String): StepsRecord?
    
    @Query("SELECT * FROM steps_records WHERE dateString >= :startDate ORDER BY dateString DESC LIMIT :limit")
    suspend fun getStepsHistory(startDate: String, limit: Int = 30): List<StepsRecord>
}
