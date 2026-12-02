package com.ghm.personalgrowth.utils

import android.content.Context
import com.ghm.personalgrowth.Database.FitnessDao
import com.ghm.personalgrowth.Database.Habit
import com.ghm.personalgrowth.Database.HabitLog
import com.ghm.personalgrowth.Database.SleepRecord
import com.ghm.personalgrowth.Fragment.WellnessHubFragment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Room-backed wellness storage with one-time SharedPreferences migration.
 */
object WellnessRoomStore {

    private const val MIGRATED = "room_migrated_v1"
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    suspend fun ensureMigrated(context: Context, dao: FitnessDao) {
        val prefs = context.getSharedPreferences(WellnessHubFragment.PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(MIGRATED, false)) return

        val today = dayFormat.format(Date())
        val sleepMinutes = prefs.getInt(WellnessHubFragment.KEY_SLEEP, -1)
        if (sleepMinutes >= 0) {
            dao.deleteSleepByDate(today)
            dao.insertSleepRecord(
                SleepRecord(
                    dateString = today,
                    sleepHours = sleepMinutes / 60.0,
                    sleepQuality = ((sleepMinutes / 480f) * 10).toInt().coerceIn(1, 10),
                    bedTime = prefs.getString("bed_time", null),
                    wakeTime = prefs.getString("wake_time", null),
                    timestamp = Date()
                )
            )
        }

        val raw = prefs.getString(WellnessHubFragment.KEY_HABITS, null)
        if (!raw.isNullOrBlank() && dao.getAllHabits().isEmpty()) {
            raw.lineSequence().forEach { line ->
                val parts = line.split("\u001f")
                if (parts.size >= 5) {
                    val habitId = dao.insertHabit(
                        Habit(
                            name = parts[0],
                            icon = listOf(parts[1], parts[2], parts[3]).joinToString("\u001f"),
                            targetFrequency = 7,
                            currentStreak = 0,
                            bestStreak = 0,
                            lastCompletedDate = if (parts[4] == "1") Date() else null
                        )
                    )
                    if (parts[4] == "1") {
                        dao.insertHabitLog(
                            HabitLog(
                                habitId = habitId,
                                dateString = today,
                                isCompleted = true,
                                note = parts.getOrNull(5),
                                timestamp = Date()
                            )
                        )
                    }
                }
            }
        }

        prefs.edit().putBoolean(MIGRATED, true).apply()
    }

    suspend fun getTodaySleepMinutes(dao: FitnessDao): Int {
        val today = dayFormat.format(Date())
        val record = dao.getSleepByDate(today) ?: return -1
        return (record.sleepHours * 60).toInt()
    }

    suspend fun saveTodaySleepMinutes(
        dao: FitnessDao,
        minutes: Int,
        bed: String?,
        wake: String?
    ) {
        val today = dayFormat.format(Date())
        dao.deleteSleepByDate(today)
        dao.insertSleepRecord(
            SleepRecord(
                dateString = today,
                sleepHours = minutes / 60.0,
                sleepQuality = ((minutes / 480f) * 10).toInt().coerceIn(1, 10),
                bedTime = bed,
                wakeTime = wake,
                timestamp = Date()
            )
        )
    }

    data class HabitLine(
        val id: Long,
        val name: String,
        val detail: String,
        val time: String,
        val category: String,
        val done: Boolean,
        val progress: String = ""
    )

    suspend fun loadHabits(dao: FitnessDao): List<HabitLine> {
        val today = dayFormat.format(Date())
        return dao.getAllHabits().map { habit ->
            val parts = (habit.icon ?: "").split("\u001f")
            val log = dao.getLogByHabitAndDate(habit.id, today)
            HabitLine(
                id = habit.id,
                name = habit.name,
                detail = parts.getOrElse(0) { "" },
                time = parts.getOrElse(1) { "" },
                category = parts.getOrElse(2) { "" },
                done = log?.isCompleted == true
            )
        }
    }

    /**
     * Saves the habit list. Habits that already exist (matched by id, else by name) are
     * updated in place so their ids stay stable for anything that links to them (challenges).
     * Returns the saved lines with their real ids.
     */
    suspend fun saveHabitLines(dao: FitnessDao, habits: List<HabitLine>): List<HabitLine> {
        val today = dayFormat.format(Date())
        val unmatched = dao.getAllHabits().toMutableList()
        val saved = ArrayList<HabitLine>(habits.size)
        habits.forEach { line ->
            val match = unmatched.firstOrNull { line.id != 0L && it.id == line.id }
                ?: unmatched.firstOrNull { it.name == line.name }
            val icon = listOf(line.detail, line.time, line.category).joinToString("\u001f")
            val id = if (match != null) {
                unmatched.remove(match)
                dao.updateHabit(
                    match.copy(
                        name = line.name,
                        icon = icon,
                        currentStreak = if (line.done) maxOf(match.currentStreak, 1) else 0,
                        bestStreak = if (line.done) maxOf(match.bestStreak, 1) else match.bestStreak,
                        lastCompletedDate = if (line.done) Date() else match.lastCompletedDate
                    )
                )
                match.id
            } else {
                dao.insertHabit(
                    Habit(
                        name = line.name,
                        icon = icon,
                        targetFrequency = 7,
                        currentStreak = if (line.done) 1 else 0,
                        bestStreak = if (line.done) 1 else 0,
                        lastCompletedDate = if (line.done) Date() else null
                    )
                )
            }
            val log = dao.getLogByHabitAndDate(id, today)
            if (line.done) {
                dao.insertHabitLog(
                    HabitLog(
                        id = log?.id ?: 0,
                        habitId = id,
                        dateString = today,
                        isCompleted = true,
                        note = log?.note,
                        timestamp = Date()
                    )
                )
            } else if (log != null && log.isCompleted) {
                dao.insertHabitLog(log.copy(isCompleted = false, timestamp = Date()))
            }
            saved.add(line.copy(id = id))
        }
        unmatched.forEach { dao.deleteHabit(it) }
        return saved
    }
}
