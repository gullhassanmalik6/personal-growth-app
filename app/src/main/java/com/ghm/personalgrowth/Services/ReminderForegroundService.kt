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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.ghm.personalgrowth.DismissReceiver
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.SnoozeReceiver
import com.ghm.personalgrowth.utils.TaskReminderRules
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

class ReminderForegroundService : Service() {
    private var textToSpeech: TextToSpeech? = null
    private lateinit var notificationManager: NotificationManager
    private var reminderDuration: Long = 0
    private var taskId: Int = 0
    private var taskName: String = ""
    private var reminderType: String = ""
    @Volatile private var isReminderActive = false
    private var reminderThread: Thread? = null
    private val session = AtomicInteger(0)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopReminder()
            return START_NOT_STICKY
        }

        val generation = session.incrementAndGet()
        isReminderActive = true
        taskId = intent?.getIntExtra(TaskReminderRules.EXTRA_TASK_ID, 0) ?: 0
        taskName = intent?.getStringExtra(TaskReminderRules.EXTRA_TASK_NAME).orEmpty()
        reminderType = intent?.getStringExtra(TaskReminderRules.EXTRA_REMINDER_TYPE).orEmpty()
        reminderDuration = intent?.getLongExtra(
            TaskReminderRules.EXTRA_REMINDER_DURATION_MS,
            DEFAULT_DURATION_MS
        ) ?: DEFAULT_DURATION_MS
        if (reminderDuration <= 0L) reminderDuration = DEFAULT_DURATION_MS

        val notification = createNotification()
        val notificationId = notificationId()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(notificationId, notification)
        }

        if (reminderType == "Voice" && textToSpeech == null) {
            textToSpeech = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    textToSpeech?.language = Locale.US
                }
            }
        }

        reminderThread?.interrupt()
        reminderThread = Thread {
            val startTime = System.currentTimeMillis()
            try {
                while (isReminderActive &&
                    session.get() == generation &&
                    System.currentTimeMillis() - startTime < reminderDuration
                ) {
                    if (reminderType == "Voice") {
                        playVoiceReminder()
                    } else {
                        notificationManager.notify(notificationId(), createNotification())
                    }
                    try {
                        Thread.sleep(REPEAT_MS)
                    } catch (interrupted: InterruptedException) {
                        break
                    }
                }
            } finally {
                if (session.get() == generation) {
                    stopReminder()
                }
            }
        }.also { it.start() }

        return START_NOT_STICKY
    }

    private fun stopReminder() {
        session.incrementAndGet()
        isReminderActive = false
        reminderThread?.interrupt()
        reminderThread = null
        if (Looper.myLooper() == Looper.getMainLooper()) {
            finishStop()
        } else {
            Handler(Looper.getMainLooper()).post { finishStop() }
        }
    }

    private fun finishStop() {
        textToSpeech?.run {
            stop()
            shutdown()
        }
        textToSpeech = null
        notificationManager.cancel(notificationId())
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            // The service was not in the foreground.
        }
        stopSelf()
    }

    private fun playVoiceReminder() {
        if (!isReminderActive) return
        textToSpeech?.stop()
        textToSpeech?.speak(
            "It's time to complete task $taskName",
            TextToSpeech.QUEUE_FLUSH,
            null,
            "reminder_tts"
        )
    }

    private fun notificationId(): Int {
        val id = if (taskId > 0) TaskReminderRules.notificationId(taskId) else taskName.hashCode()
        return if (id == 0) 1 else id
    }

    private fun createNotification(): Notification {
        val snoozeIntent = Intent(this, SnoozeReceiver::class.java).apply {
            putExtra(TaskReminderRules.EXTRA_TASK_ID, taskId)
            putExtra(TaskReminderRules.EXTRA_TASK_NAME, taskName)
            putExtra(TaskReminderRules.EXTRA_REMINDER_DURATION_MS, reminderDuration)
            putExtra(TaskReminderRules.EXTRA_REMINDER_TYPE, reminderType)
        }
        val dismissIntent = Intent(this, DismissReceiver::class.java).apply {
            putExtra(TaskReminderRules.EXTRA_TASK_ID, taskId)
            putExtra(TaskReminderRules.EXTRA_TASK_NAME, taskName)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val snoozePendingIntent = PendingIntent.getBroadcast(this, taskId, snoozeIntent, flags)
        val dismissPendingIntent = PendingIntent.getBroadcast(
            this,
            taskId xor DISMISS_REQUEST_SALT,
            dismissIntent,
            flags
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.baseline_add_24)
            .setContentTitle("Task Reminder")
            .setContentText("It's time to start or complete: $taskName")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .addAction(R.drawable.ic_clock, "Snooze", snoozePendingIntent)
            .addAction(R.drawable.ic_calendar, "Dismiss", dismissPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        isReminderActive = false
        reminderThread?.interrupt()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.ghm.personalgrowth.ACTION_STOP"
        private const val CHANNEL_ID = "task_reminder_channel"
        private const val DISMISS_REQUEST_SALT = 0x5A5A5A5A
        private const val DEFAULT_DURATION_MS = 2 * 60 * 1000L
        private const val REPEAT_MS = 5_000L

        /**
         * Stops a reminder that is already running. Uses [startService], not
         * [Context.startForegroundService], because the stop path does not call
         * [startForeground]. If the service is not running, the background
         * start restriction throws and there is nothing to stop.
         */
        fun requestStop(context: Context) {
            val intent = Intent(context, ReminderForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: IllegalStateException) {
                // App is in the background and the service is not running.
            }
        }
    }
}
