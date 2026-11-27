package com.ghm.personalgrowth.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ghm.personalgrowth.TimetableReminderReceiver
import java.util.Locale

/**
 * One exact alarm per timetable slot id, at the next start time.
 * Separate request-code range from [TaskReminders].
 */
object TimetableReminders {
    const val CHANNEL_ID = "timetable_channel"
    const val EXTRA_SLOT_ID = "timetable_slot_id"
    const val EXTRA_TITLE = "timetable_title"
    const val EXTRA_END_MINUTE = "timetable_end_minute"

    private const val REQUEST_BASE = 1_000_000

    fun alarmRequestCode(slotId: Long): Int = REQUEST_BASE + slotId.toInt()

    fun notificationId(slotId: Long): Int = REQUEST_BASE + slotId.toInt()

    fun cancel(context: Context, slotIds: Collection<Long>) {
        slotIds.filter { it > 0L }.distinct().forEach { id ->
            cancelRequestCode(context, alarmRequestCode(id))
        }
    }

    fun resync(
        context: Context,
        previousIds: Collection<Long>,
        slots: List<TimetableRoomStore.Slot>
    ) {
        cancel(context, previousIds + slots.map { it.id })
        slots.forEach { schedule(context, it) }
    }

    fun syncAll(context: Context, slots: List<TimetableRoomStore.Slot>) {
        resync(context, emptyList(), slots)
    }

    fun schedule(context: Context, slot: TimetableRoomStore.Slot) {
        if (!slot.notificationsEnabled || slot.id <= 0L) return
        val triggerAt = TimetableWeeks.nextFireMillis(
            repeatsWeekly = slot.repeatsWeekly,
            anchorDayKey = slot.dayKey,
            startMinute = slot.start,
            nowMillis = System.currentTimeMillis()
        ) ?: return
        val pending = alarmPending(
            context,
            alarmRequestCode(slot.id),
            Intent(context, TimetableReminderReceiver::class.java).apply {
                putExtra(EXTRA_SLOT_ID, slot.id)
                putExtra(EXTRA_TITLE, slot.title)
                putExtra(EXTRA_END_MINUTE, slot.end)
            }
        )
        ReminderAlarms.schedule(context, triggerAt, pending)
    }

    fun hourLabel(minutes: Int): String {
        val hour24 = ((minutes / 60) % 24 + 24) % 24
        val minute = ((minutes % 60) + 60) % 60
        val marker = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, marker)
    }

    private fun alarmPending(context: Context, requestCode: Int, intent: Intent): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun cancelRequestCode(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, TimetableReminderReceiver::class.java)
        val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        PendingIntent.getBroadcast(context, requestCode, intent, flags)?.let { pending ->
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }
}
