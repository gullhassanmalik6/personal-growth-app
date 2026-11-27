package com.ghm.personalgrowth

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.utils.TaskReminders
import com.ghm.personalgrowth.utils.TimetableReminders
import com.ghm.personalgrowth.utils.TimetableRoomStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Reloads future task and timetable reminders after the device boots. Alarms do not survive reboot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != ACTION_QUICKBOOT &&
            action != ACTION_HTC_QUICKBOOT
        ) {
            return
        }
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val database = (appContext as MyApp).taskDatabase
                database.taskDao().getAllTasks().forEach { task ->
                    TaskReminders.sync(appContext, task, previousName = task.name)
                }
                val slots = TimetableRoomStore.load(database.timeTableDao())
                TimetableReminders.syncAll(appContext, slots)
            } catch (error: Exception) {
                Log.e("BootReceiver", "Could not restore reminders", error)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_QUICKBOOT = "android.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_HTC_QUICKBOOT = "com.htc.intent.action.QUICKBOOT_POWERON"
    }
}
