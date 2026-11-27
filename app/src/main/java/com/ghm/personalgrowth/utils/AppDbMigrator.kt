package com.ghm.personalgrowth.utils

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.TaskDatabase
import com.ghm.personalgrowth.Database.TimeTableDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One-time merges of legacy single-purpose Room DBs into [FitnessDatabase].
 */
object AppDbMigrator {
    private const val PREFS = "db_migrations"
    private const val KEY_TASKS = "tasks_merged_into_fitness_v1"
    private const val KEY_TIMETABLE = "timetable_merged_into_fitness_v1"
    private const val TAG = "AppDbMigrator"

    suspend fun migrateAll(context: Context, appDatabase: FitnessDatabase) {
        WaterDbMigrator.migrateIfNeeded(context, appDatabase)
        migrateTasks(context, appDatabase)
        migrateTimetable(context, appDatabase)
    }

    private suspend fun migrateTasks(context: Context, appDatabase: FitnessDatabase) {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_TASKS, false)) return@withContext
            val oldFile = context.getDatabasePath("task_database")
            if (!oldFile.exists()) {
                prefs.edit().putBoolean(KEY_TASKS, true).apply()
                return@withContext
            }
            try {
                if (appDatabase.taskDao().getAllTasks().isEmpty()) {
                    val legacy = Room.databaseBuilder(
                        context.applicationContext,
                        TaskDatabase::class.java,
                        "task_database"
                    ).addMigrations(TaskDatabase.MIGRATION_1_2, TaskDatabase.MIGRATION_2_3)
                        .build()
                    legacy.taskDao().getAllTasks().forEach { task ->
                        appDatabase.taskDao().insertTask(task.copy(id = 0))
                    }
                    legacy.close()
                }
                context.deleteDatabase("task_database")
                prefs.edit().putBoolean(KEY_TASKS, true).apply()
            } catch (error: Exception) {
                Log.e(TAG, "Task DB merge failed; will retry next launch", error)
            }
        }
    }

    private suspend fun migrateTimetable(context: Context, appDatabase: FitnessDatabase) {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(KEY_TIMETABLE, false)) return@withContext
            val oldFile = context.getDatabasePath("timetable_database")
            if (!oldFile.exists()) {
                prefs.edit().putBoolean(KEY_TIMETABLE, true).apply()
                return@withContext
            }
            try {
                if (appDatabase.timeTableDao().getAllEvents().isEmpty()) {
                    val legacy = Room.databaseBuilder(
                        context.applicationContext,
                        TimeTableDatabase::class.java,
                        "timetable_database"
                    ).addMigrations(TimeTableDatabase.MIGRATION_3_4)
                        .fallbackToDestructiveMigration()
                        .build()
                    legacy.timeTableDao().getAllEvents().forEach { event ->
                        appDatabase.timeTableDao().insert(event.copy(id = 0L))
                    }
                    legacy.close()
                }
                context.deleteDatabase("timetable_database")
                prefs.edit().putBoolean(KEY_TIMETABLE, true).apply()
            } catch (error: Exception) {
                Log.e(TAG, "Timetable DB merge failed; will retry next launch", error)
            }
        }
    }
}
