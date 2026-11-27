package com.ghm.personalgrowth.utils

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.Services.ReminderForegroundService

/**
 * One alarm per task id. Also cancels alarms scheduled by older builds that
 * used the task name hash as the request code.
 */
object TaskReminders {

    fun sync(context: Context, task: Task, previousName: String? = null): Boolean {
        val names = listOfNotNull(task.name, previousName).filter { it.isNotBlank() }.distinct()
        cancel(context, task.id, *names.toTypedArray())
        if (!TaskReminderRules.shouldSchedule(
                alertEnabled = task.alertEnabled,
                isCompleted = task.isCompleted,
                reminderAtMillis = task.reminderTime?.time,
                nowMillis = System.currentTimeMillis()
            )
        ) {
            return false
        }
        val triggerAt = task.reminderTime?.time ?: return false
        scheduleAt(
            context = context,
            taskId = task.id,
            taskName = task.name,
            reminderType = task.reminderType,
            durationMillis = TaskReminderRules.durationMillis(task.reminderDuration),
            triggerAtMillis = triggerAt
        )
        return true
    }

    fun scheduleAt(
        context: Context,
        taskId: Int,
        taskName: String,
        reminderType: String?,
        durationMillis: Long,
        triggerAtMillis: Long
    ) {
        if (taskId <= 0 || triggerAtMillis <= System.currentTimeMillis()) return
        val pending = alarmPending(
            context,
            TaskReminderRules.alarmRequestCode(taskId),
            serviceIntent(context, taskId, taskName, reminderType, durationMillis)
        )
        ReminderAlarms.schedule(context, triggerAtMillis, pending)
    }

    fun cancel(context: Context, taskId: Int, vararg names: String?) {
        if (taskId > 0) {
            cancelRequestCode(context, TaskReminderRules.alarmRequestCode(taskId))
        }
        names.filterNotNull().filter { it.isNotBlank() }.distinct().forEach { name ->
            cancelRequestCode(context, TaskReminderRules.legacyRequestCode(name))
        }
        val notifications = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (taskId > 0) notifications.cancel(TaskReminderRules.notificationId(taskId))
        names.filterNotNull().filter { it.isNotBlank() }.distinct().forEach { name ->
            notifications.cancel(name.hashCode())
        }
    }

    private fun serviceIntent(
        context: Context,
        taskId: Int,
        taskName: String,
        reminderType: String?,
        durationMillis: Long
    ): Intent {
        return Intent(context, ReminderForegroundService::class.java).apply {
            putExtra(TaskReminderRules.EXTRA_TASK_ID, taskId)
            putExtra(TaskReminderRules.EXTRA_TASK_NAME, taskName)
            putExtra(TaskReminderRules.EXTRA_REMINDER_TYPE, reminderType)
            putExtra(TaskReminderRules.EXTRA_REMINDER_DURATION_MS, durationMillis)
        }
    }

    private fun alarmPending(context: Context, requestCode: Int, intent: Intent): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, flags)
        } else {
            PendingIntent.getService(context, requestCode, intent, flags)
        }
    }

    private fun cancelRequestCode(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderForegroundService::class.java)
        val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        PendingIntent.getService(context, requestCode, intent, flags)?.let { pending ->
            alarmManager.cancel(pending)
            pending.cancel()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, flags)?.let { pending ->
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }
}
