package com.ghm.personalgrowth.utils

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.WaterIntakeDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One-time copy of water rows from the legacy water_intake_database into fitness_database.
 */
object WaterDbMigrator {
    private const val PREFS = "db_migrations"
    private const val KEY_WATER_MERGED = "water_merged_into_fitness_v1"
    private const val TAG = "WaterDbMigrator"

    suspend fun migrateIfNeeded(context: Context, fitnessDatabase: FitnessDatabase) {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_WATER_MERGED, false)) return@withContext

            val oldFile = context.getDatabasePath("water_intake_database")
            if (!oldFile.exists()) {
                prefs.edit().putBoolean(KEY_WATER_MERGED, true).apply()
                return@withContext
            }

            try {
                val legacy = Room.databaseBuilder(
                    context.applicationContext,
                    WaterIntakeDatabase::class.java,
                    "water_intake_database"
                ).fallbackToDestructiveMigration().build()

                val settings = legacy.waterIntakeSettingsDao().getSettings()
                if (settings != null && fitnessDatabase.waterIntakeSettingsDao().getSettings() == null) {
                    fitnessDatabase.waterIntakeSettingsDao().insertOrUpdateSettings(settings)
                }

                // Copy recent history by reading common date keys from settings/default today
                // and a wide window via raw queries is unnecessary; legacy DAO has date queries.
                // Pull known days from history API when goal exists; otherwise skip empty DB.
                val history = legacy.waterIntakeDao().getWaterIntakeHistory("1970-01-01", 3650)
                history.forEach { day ->
                    val rows = legacy.waterIntakeDao().getWaterIntakeByDate(day.dateString)
                    rows.forEach { row ->
                        fitnessDatabase.waterIntakeDao().insertWaterIntake(row.copy(id = 0))
                    }
                }

                legacy.close()
                context.deleteDatabase("water_intake_database")
                prefs.edit().putBoolean(KEY_WATER_MERGED, true).apply()
            } catch (error: Exception) {
                Log.e(TAG, "Water DB merge failed; will retry next launch", error)
            }
        }
    }
}
