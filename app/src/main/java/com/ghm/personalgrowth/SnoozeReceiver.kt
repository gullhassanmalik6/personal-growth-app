// Updated SnoozeReceiver.kt
package com.ghm.personalgrowth

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import com.ghm.personalgrowth.Services.ReminderForegroundService

class SnoozeReceiver : BroadcastReceiver() {

    companion object {
        const val SNOOZE_DURATION = 10 * 60 * 1000L // 10 minutes in milliseconds
    }

    override fun onReceive(context: Context, intent: Intent) {
        val taskName = intent.getStringExtra("taskName") ?: return
        val reminderType = intent.getStringExtra("reminderType") ?: ""
        val reminderDuration = intent.getLongExtra("reminderDuration", 2 * 60 * 1000L)

        // 1. First, stop the current reminder service
        val stopIntent = Intent(context, ReminderForegroundService::class.java).apply {
            action = ReminderForegroundService.ACTION_STOP
            putExtra("taskName", taskName)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(stopIntent)
        } else {
            context.startService(stopIntent)
        }

        // 2. Cancel the current notification
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(taskName.hashCode())

        // 3. Schedule a new reminder after snooze duration
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val snoozeTime = System.currentTimeMillis() + SNOOZE_DURATION

        val serviceIntent = Intent(context, ReminderForegroundService::class.java).apply {
            putExtra("taskName", taskName)
            putExtra("reminderType", reminderType)
            putExtra("reminderDuration", reminderDuration)
        }

        val pendingIntent = PendingIntent.getService(
            context,
            taskName.hashCode(), // Same request code as original
            serviceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                snoozeTime,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                snoozeTime,
                pendingIntent
            )
        }

        // 4. Show a toast to confirm snooze
        Toast.makeText(context, "Reminder snoozed for 10 minutes", Toast.LENGTH_SHORT).show()
    }
}