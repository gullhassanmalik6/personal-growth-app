package com.ghm.personalgrowth.utils

import android.content.Context
import com.ghm.personalgrowth.Database.TimeTable
import com.ghm.personalgrowth.Database.TimeTableDao

object TimetableRoomStore {

    private const val PREFS = "timetable_ui"
    private const val KEY_EVENTS = "events"
    private const val MIGRATED = "room_migrated_v1"
    private const val KEY_LATE_HOURS = "extra_late_hours"

    data class Slot(
        val id: Long = 0L,
        val title: String,
        val start: Int,
        val end: Int,
        val category: String,
        val note: String,
        val done: Boolean,
        val dayKey: String,
        val colorIndex: Int = 0,
        val repeatsWeekly: Boolean = false,
        val doneOn: String = "",
        val notificationsEnabled: Boolean = false
    )

    fun loadExtraLateHours(context: Context): Int {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_LATE_HOURS, 0)
            .coerceIn(0, 5)
    }

    fun saveExtraLateHours(context: Context, hours: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_LATE_HOURS, hours.coerceIn(0, 5))
            .apply()
    }

    suspend fun ensureMigrated(context: Context, dao: TimeTableDao) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(MIGRATED, false)) return
        val raw = prefs.getString(KEY_EVENTS, null)
        if (!raw.isNullOrBlank() && dao.getAllEvents().isEmpty()) {
            raw.lineSequence().mapNotNull { line ->
                val parts = line.split("\u001f")
                if (parts.size < 7) null
                else Slot(
                    title = parts[0],
                    start = parts[1].toIntOrNull() ?: 0,
                    end = parts[2].toIntOrNull() ?: 0,
                    category = parts[3],
                    note = parts[4],
                    done = parts[5] == "1",
                    dayKey = parts[6],
                    colorIndex = 0
                )
            }.forEach { slot ->
                dao.insert(toEntity(slot))
            }
        }
        prefs.edit().putBoolean(MIGRATED, true).apply()
    }

    suspend fun load(dao: TimeTableDao): List<Slot> {
        return dao.getAllEvents().map { entity ->
            Slot(
                id = entity.id,
                title = entity.title,
                start = entity.startMinute.takeIf { it > 0 } ?: parseLegacyStart(entity.startTime),
                end = entity.endMinute,
                category = entity.category.ifBlank { "study" },
                note = entity.note,
                done = entity.done,
                dayKey = entity.dayKey.ifBlank { entity.day },
                colorIndex = normalizeColorIndex(entity.color),
                repeatsWeekly = entity.repeatsWeekly,
                doneOn = entity.doneOn,
                notificationsEnabled = entity.notificationsEnabled
            )
        }
    }

    suspend fun save(dao: TimeTableDao, events: List<Slot>) {
        dao.deleteAll()
        events.forEach { dao.insert(toEntity(it.copy(id = 0L))) }
    }

    private fun toEntity(slot: Slot): TimeTable {
        return TimeTable(
            id = slot.id,
            title = slot.title,
            startMinute = slot.start,
            endMinute = slot.end,
            dayKey = slot.dayKey,
            category = slot.category,
            note = slot.note,
            done = slot.done,
            repeatsWeekly = slot.repeatsWeekly,
            doneOn = slot.doneOn,
            color = normalizeColorIndex(slot.colorIndex),
            notificationsEnabled = slot.notificationsEnabled,
            startTime = "${slot.start}-${slot.end}",
            day = slot.dayKey,
            rowIndex = slot.start
        )
    }

    private fun normalizeColorIndex(value: Int): Int {
        // Older rows stored category.hashCode(); map those to a stable palette index.
        if (value in 0..6) return value
        return (kotlin.math.abs(value) % 7)
    }

    private fun parseLegacyStart(value: String): Int {
        val parts = value.split("-")
        return parts.firstOrNull()?.toIntOrNull() ?: 0
    }
}
