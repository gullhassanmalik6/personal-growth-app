package com.ghm.personalgrowth.Database

import androidx.room.*
import java.util.Date

@Dao
interface WaterIntakeDao {
    
    @Insert
    suspend fun insertWaterIntake(waterIntake: WaterIntake): Long
    
    @Query("SELECT * FROM water_intake WHERE dateString = :date")
    suspend fun getWaterIntakeByDate(date: String): List<WaterIntake>
    
    @Query("SELECT SUM(amount) as totalAmount FROM water_intake WHERE dateString = :date")
    suspend fun getTotalWaterByDate(date: String): Double?
    
    @Query("""
        SELECT dateString, SUM(amount) as totalAmount 
        FROM water_intake 
        WHERE dateString >= :startDate 
        GROUP BY dateString 
        ORDER BY dateString DESC 
        LIMIT :days
    """)
    suspend fun getWaterIntakeHistory(startDate: String, days: Int): List<WaterIntakeHistory>
    
    @Query("DELETE FROM water_intake WHERE id = :id")
    suspend fun deleteWaterIntake(id: Long)
    
    @Query("DELETE FROM water_intake WHERE dateString = :date")
    suspend fun deleteWaterIntakeByDate(date: String)
    
    data class WaterIntakeHistory(
        val dateString: String,
        val totalAmount: Double?
    )
}

