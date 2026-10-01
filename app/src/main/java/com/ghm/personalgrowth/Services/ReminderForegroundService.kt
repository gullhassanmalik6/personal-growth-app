package com.ghm.personalgrowth.Services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.ghm.personalgrowth.DismissReceiver
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.SnoozeReceiver
import java.util.*

class ReminderForegroundService : Service() {
    companion object {
        const val ACTION_STOP = "com.ghm.personalgrowth.ACTION_STOP"
    }
    private var textToSpeech: TextToSpeech? = null
    private lateinit var notificationManager: NotificationManager
    private var reminderDuration: Long = 0
    private var taskName: String = ""
    private var reminderType: String = ""
    @Volatile private var isReminderActive = true
    private var reminderThread: Thread? = null

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()


    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopReminder()
                return START_NOT_STICKY
            }
        }

        taskName = intent?.getStringExtra("taskName") ?: ""
        reminderType = intent?.getStringExtra("reminderType") ?: ""
        reminderDuration = intent?.getLongExtra("reminderDuration", 2 * 60 * 1000L) ?: 2 * 60 * 1000L

        val notification = createNotification(taskName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(1, notification)
        }

        // Initialize TTS only if needed
        if (reminderType == "Voice" && textToSpeech == null) {
            textToSpeech = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    textToSpeech?.language = Locale.US
                }
            }
        }

        reminderThread = Thread {
            val startTime = System.currentTimeMillis()
            while (isReminderActive && System.currentTimeMillis() - startTime < reminderDuration) {
                if (!isReminderActive) break

                if (reminderType == "Voice") {
                    playVoiceReminder(taskName)
                } else {
                    showNotification(taskName)
                }

                try {
                    Thread.sleep(5000) // Reduce frequency to every 5 seconds
                } catch (e: InterruptedException) {
                    break
                }
            }
            stopSelf()
        }.also { it.start() }

        return START_STICKY
    }


    private fun stopReminder() {
        isReminderActive = false
        reminderThread?.interrupt()

        textToSpeech?.run {
            stop()
            shutdown()
        }
        textToSpeech = null

        stopForeground(true)
        stopSelf()
    }

    private fun playVoiceReminder(taskName: String) {
        if (!isReminderActive) return

        textToSpeech?.stop() // Stop any ongoing speech
        textToSpeech?.speak(
            "It's time to complete task $taskName",
            TextToSpeech.QUEUE_FLUSH,
            null,
            "reminder_tts"
        )
    }
    private fun showNotification(taskName: String) {
        val notification = createNotification(taskName)
        notificationManager.notify(taskName.hashCode(), notification)
    }

    private fun createNotification(taskName: String): Notification {
        val channelId = "task_reminder_channel"

        // Create notification channel for Android O and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Task Reminders", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        // Snooze action
        val snoozeIntent = Intent(this, SnoozeReceiver::class.java).apply {
            putExtra("taskName", taskName)
            putExtra("reminderDuration", reminderDuration)
            putExtra("reminderType", reminderType) // Pass reminder type
        }

        val snoozePendingIntent = PendingIntent.getBroadcast(
            this,
            taskName.hashCode(), // Use same request code as dismiss
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

// Dismiss action
        val dismissIntent = Intent(this, DismissReceiver::class.java).apply {
            putExtra("taskName", taskName)
            putExtra("reminderType", reminderType) // Include reminder type
        }

        val dismissPendingIntent = PendingIntent.getBroadcast(
            this,
            taskName.hashCode(), // Use taskName hash as request code
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build the notification
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.baseline_add_24) // Replace with your notification icon
            .setContentTitle("Task Reminder")
            .setContentText("It's time to start or complete: $taskName")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(R.drawable.ic_clock, "Snooze", snoozePendingIntent) // Add snooze action
            .addAction(R.drawable.ic_calendar, "Dismiss", dismissPendingIntent) // Add dismiss action
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "task_reminder_channel",
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopReminder()
        isReminderActive = false // Stop the reminder loop
        textToSpeech?.shutdown() // Stop text-to-speech
    }
}