package com.ghm.personalgrowth.Database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [WaterIntake::class, WaterIntakeSettings::class], 
    version = 1
)
@TypeConverters(Converters::class)
abstract class WaterIntakeDatabase : RoomDatabase() {
    abstract fun waterIntakeDao(): WaterIntakeDao
    abstract fun waterIntakeSettingsDao(): WaterIntakeSettingsDao
    
    companion object {
        @Volatile
        private var INSTANCE: WaterIntakeDatabase? = null
        
        fun getDatabase(context: Context): WaterIntakeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WaterIntakeDatabase::class.java,
                    "water_intake_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

