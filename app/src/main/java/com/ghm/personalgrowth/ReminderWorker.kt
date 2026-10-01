

package com.ghm.personalgrowth

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.delay
import java.util.*

class ReminderWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {

    private var textToSpeech: TextToSpeech? = null
    private var isReminderActive = true // Flag to control reminder loop

    override suspend fun doWork(): Result {
        val taskName = inputData.getString("taskName") ?: ""
        val reminderType = inputData.getString("reminderType") ?: ""
        val reminderDuration = inputData.getLong("reminderDuration", 2 * 60 * 1000L) // Default: 2 minutes
        val snoozeDuration = inputData.getLong("snoozeDuration", 5 * 60 * 1000L) // Default snooze: 5 minutes

        // Continuously show reminders until the user dismisses or snoozes
        while (isReminderActive) {
            // Show the reminder
            if (reminderType == "Voice") {
                playVoiceReminder(taskName)
            } else {
                showNotification(taskName, snoozeDuration)
            }

            // Wait for the reminder duration before showing the next reminder
            delay(reminderDuration)
        }

        return Result.success()
    }

    private fun playVoiceReminder(taskName: String) {
        textToSpeech = TextToSpeech(applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech?.language = Locale.US
                textToSpeech?.speak("It's time to complete task $taskName", TextToSpeech.QUEUE_FLUSH, null, null)
            }
        }
    }

    @SuppressLint("NotificationPermission")
    private fun showNotification(taskName: String, snoozeDuration: Long) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "task_reminder_channel"

        // Create notification channel for Android O and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Task Reminders", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        // Snooze action
        val snoozeIntent = Intent(applicationContext, SnoozeReceiver::class.java).apply {
            putExtra("taskName", taskName)
            putExtra("snoozeDuration", snoozeDuration)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            0,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss action
        val dismissIntent = Intent(applicationContext, DismissReceiver::class.java).apply {
            putExtra("taskName", taskName)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build the notification
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.baseline_add_24) // Replace with your notification icon
            .setContentTitle("Task Reminder")
            .setContentText("It's time to start or complete: $taskName")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(R.drawable.ic_clock, "Snooze", snoozePendingIntent) // Add snooze action
            .addAction(R.drawable.ic_calendar, "Dismiss", dismissPendingIntent) // Add dismiss action
            .build()

        notificationManager.notify(taskName.hashCode(), notification) // Use taskName hash as notification ID
    }

    // Stop the reminder loop
    fun stopReminder() {
        isReminderActive = false
    }
}
