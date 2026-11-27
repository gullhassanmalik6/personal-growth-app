package com.ghm.personalgrowth

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.ghm.personalgrowth.Activities.MainActivity
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.utils.TimetableReminders
import com.ghm.personalgrowth.utils.TimetableRoomStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Fires a one-shot start notification for a timetable block, then reschedules
 * the next weekly occurrence when needed.
 */
class TimetableReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val slotId = intent.getLongExtra(TimetableReminders.EXTRA_SLOT_ID, 0L)
        if (slotId <= 0L) return
        val title = intent.getStringExtra(TimetableReminders.EXTRA_TITLE).orEmpty()
            .ifBlank { context.getString(R.string.timetable_title) }
        val endMinute = intent.getIntExtra(TimetableReminders.EXTRA_END_MINUTE, 0)
        val until = context.getString(
            R.string.timetable_reminder_until,
            TimetableReminders.hourLabel(endMinute)
        )

        val openApp = PendingIntent.getActivity(
            context,
            TimetableReminders.alarmRequestCode(slotId),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, TimetableReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_clock)
            .setContentTitle(title)
            .setContentText(until)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(TimetableReminders.notificationId(slotId), notification)

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = (appContext as MyApp).timetableDatabase.timeTableDao()
                val slot = TimetableRoomStore.load(dao).firstOrNull { it.id == slotId }
                if (slot != null && slot.notificationsEnabled && slot.repeatsWeekly) {
                    TimetableReminders.schedule(appContext, slot)
                }
            } catch (error: Exception) {
                Log.e(TAG, "Could not reschedule timetable reminder", error)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "TimetableReminder"
    }
}
