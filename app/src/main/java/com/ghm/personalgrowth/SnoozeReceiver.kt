package com.ghm.personalgrowth

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.ghm.personalgrowth.Services.ReminderForegroundService
import com.ghm.personalgrowth.utils.TaskReminderRules
import com.ghm.personalgrowth.utils.TaskReminders

class SnoozeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskName = intent.getStringExtra(TaskReminderRules.EXTRA_TASK_NAME)
            ?: intent.getStringExtra("taskName")
            ?: return
        val taskId = intent.getIntExtra(TaskReminderRules.EXTRA_TASK_ID, 0)
        val reminderType = intent.getStringExtra(TaskReminderRules.EXTRA_REMINDER_TYPE)
        val reminderDuration = intent.getLongExtra(
            TaskReminderRules.EXTRA_REMINDER_DURATION_MS,
            2 * 60 * 1000L
        )

        ReminderForegroundService.requestStop(context)
        TaskReminders.cancel(context, taskId, taskName)

        if (taskId > 0) {
            TaskReminders.scheduleAt(
                context = context,
                taskId = taskId,
                taskName = taskName,
                reminderType = reminderType,
                durationMillis = reminderDuration,
                triggerAtMillis = System.currentTimeMillis() + SNOOZE_DURATION_MS
            )
        }

        Toast.makeText(context, "Reminder snoozed for 10 minutes", Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val SNOOZE_DURATION_MS = 10 * 60 * 1000L
    }
}
