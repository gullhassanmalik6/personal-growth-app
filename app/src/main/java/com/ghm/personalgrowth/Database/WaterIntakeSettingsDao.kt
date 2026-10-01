package com.ghm.personalgrowth.Database

import androidx.room.*

@Dao
interface WaterIntakeSettingsDao {
    
    @Query("SELECT * FROM water_intake_settings LIMIT 1")
    suspend fun getSettings(): WaterIntakeSettings?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSettings(settings: WaterIntakeSettings)
    
    @Update
    suspend fun updateSettings(settings: WaterIntakeSettings)
}

