package com.ghm.personalgrowth.Database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ghm.personalgrowth.BuildConfig

/** Legacy DB — open only from [com.ghm.personalgrowth.utils.WaterDbMigrator]. */
@Database(
    entities = [WaterIntake::class, WaterIntakeSettings::class],
    version = 1,
    exportSchema = false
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
                val builder = Room.databaseBuilder(
                    context.applicationContext,
                    WaterIntakeDatabase::class.java,
                    "water_intake_database"
                )
                if (BuildConfig.DEBUG) {
                    builder.fallbackToDestructiveMigration()
                }
                val instance = builder.build()
                INSTANCE = instance
                instance
            }
        }
    }
}
