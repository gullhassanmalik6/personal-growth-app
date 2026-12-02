package com.ghm.personalgrowth.Database

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.utils.AppDbMigrator
import com.ghm.personalgrowth.utils.StepCounterHelper
import com.ghm.personalgrowth.utils.TaskReminders
import com.ghm.personalgrowth.utils.TimetableReminders
import com.ghm.personalgrowth.utils.TimetableRoomStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyApp : Application() {
    /** Unified Room database (fitness, water, tasks, timetable). */
    lateinit var fitnessDatabase: FitnessDatabase
    lateinit var stepCounterHelper: StepCounterHelper

    /** Compatibility aliases — all point at the unified DB. */
    val taskDatabase: FitnessDatabase get() = fitnessDatabase
    val timetableDatabase: FitnessDatabase get() = fitnessDatabase

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        fitnessDatabase = FitnessDatabase.getDatabase(applicationContext)
        stepCounterHelper = StepCounterHelper(applicationContext, fitnessDatabase)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            AppDbMigrator.migrateAll(applicationContext, fitnessDatabase)
            runCatching {
                com.ghm.personalgrowth.challenges.ChallengeCatalog.seed(fitnessDatabase.challengeDao())
            }
            restoreReminders()
        }
    }

    private suspend fun restoreReminders() {
        try {
            fitnessDatabase.taskDao().getAllTasks().forEach { task ->
                TaskReminders.sync(applicationContext, task, previousName = task.name)
            }
            val slots = TimetableRoomStore.load(fitnessDatabase.timeTableDao())
            TimetableReminders.syncAll(applicationContext, slots)
        } catch (error: Exception) {
            Log.e("MyApp", "Could not restore reminders", error)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TimetableReminders.CHANNEL_ID,
                getString(R.string.timetable_reminder_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.timetable_reminder_channel_desc)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
}
