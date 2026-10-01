// MyApp.kt
package com.ghm.personalgrowth.Database

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.room.Room

class MyApp : Application() {
    lateinit var taskDatabase: TaskDatabase
    lateinit var timetableDatabase: TimeTableDatabase
    lateinit var waterIntakeDatabase: WaterIntakeDatabase
    lateinit var fitnessDatabase: FitnessDatabase

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        // Initialize TaskDatabase
        taskDatabase = Room.databaseBuilder(
            applicationContext,
            TaskDatabase::class.java,
            "task_database"
        )
            .addMigrations(TaskDatabase.MIGRATION_1_2)
            .build()

        // Initialize TimeTableDatabase
        timetableDatabase = Room.databaseBuilder(
            applicationContext,
            TimeTableDatabase::class.java,
            "timetable_database"
        )
            .fallbackToDestructiveMigration()
            .build()

        // Initialize WaterIntakeDatabase
        waterIntakeDatabase = WaterIntakeDatabase.getDatabase(applicationContext)
        
        // Initialize FitnessDatabase
        fitnessDatabase = FitnessDatabase.getDatabase(applicationContext)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "timetable_channel",
                "Timetable Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for timetable tasks"
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
}