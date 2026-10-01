// NotificationReceiver.kt
package com.ghm.personalgrowth

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Task Reminder"
        val id = intent.getIntExtra("id", 0)

        val notification = NotificationCompat.Builder(context, "timetable_channel")
            .setSmallIcon(R.drawable.ic_clock) // Ensure you have this drawable
            .setContentTitle(title)
            .setContentText("Your task is starting now!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(id, notification)
    }
}