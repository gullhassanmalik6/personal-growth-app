package com.ghm.personalgrowth

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ghm.personalgrowth.Services.ReminderForegroundService
import com.ghm.personalgrowth.utils.TaskReminderRules
import com.ghm.personalgrowth.utils.TaskReminders

class DismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskName = intent.getStringExtra(TaskReminderRules.EXTRA_TASK_NAME)
            ?: intent.getStringExtra("taskName")
        val taskId = intent.getIntExtra(TaskReminderRules.EXTRA_TASK_ID, 0)
        ReminderForegroundService.requestStop(context)
        TaskReminders.cancel(context, taskId, taskName)
    }
}
