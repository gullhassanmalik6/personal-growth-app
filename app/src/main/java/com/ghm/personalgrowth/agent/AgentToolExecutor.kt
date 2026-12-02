package com.ghm.personalgrowth.agent

import android.content.Context
import com.ghm.personalgrowth.Database.ChallengeStatus
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.Habit
import com.ghm.personalgrowth.Database.HabitLog
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.SleepRecord
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.Database.WaterIntake
import com.ghm.personalgrowth.Database.Workout
import com.ghm.personalgrowth.challenges.ChallengeRepository
import com.ghm.personalgrowth.utils.TaskReminders
import com.ghm.personalgrowth.utils.TaskSchedulingRules
import com.ghm.personalgrowth.utils.TimetableRoomStore
import com.ghm.personalgrowth.utils.TimetableWeeks
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class AgentToolExecutor(
    private val context: Context,
    private val db: FitnessDatabase
) {
    private val gson = Gson()
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val challenges by lazy {
        ChallengeRepository(db.challengeDao(), db.fitnessDao(), db.waterIntakeDao())
    }

    suspend fun execute(
        toolName: String,
        argumentsJson: String,
        confirmed: Boolean
    ): AgentToolResult {
        val args = parseArgs(argumentsJson)
        if (AgentToolRisk.requiresConfirmation(toolName) && !confirmed) {
            return AgentToolResult(
                ok = true,
                message = "Awaiting confirmation",
                needsConfirmation = true,
                previewTitle = previewTitle(toolName, args),
                previewSummary = previewSummary(toolName, args),
                data = args
            )
        }
        return try {
            when (toolName) {
                "get_tasks" -> getTasks(args)
                "create_task_draft" -> createTask(args)
                "complete_task" -> completeTask(args)
                "delete_task" -> deleteTask(args)
                "schedule_task" -> scheduleTask(args)
                "unschedule_task" -> unscheduleTask(args)
                "get_schedule_for_date" -> getSchedule(args)
                "get_available_slots" -> getAvailableSlots(args)
                "create_schedule_draft" -> createSchedule(args)
                "get_reminders" -> getReminders()
                "create_reminder" -> createReminder(args)
                "cancel_reminder" -> cancelReminder(args)
                "get_steps_summary" -> getSteps()
                "get_workout_data" -> getWorkouts(args)
                "record_workout" -> recordWorkout(args)
                "get_water_intake" -> getWater(args)
                "record_water_intake" -> recordWater(args)
                "get_nutrition_summary" -> getNutrition(args)
                "get_sleep_data" -> getSleep(args)
                "update_sleep_record" -> updateSleep(args)
                "get_habits" -> getHabits()
                "create_habit" -> createHabit(args)
                "record_habit_completion" -> recordHabit(args)
                "get_challenge_library" -> getChallengeLibrary(args)
                "start_challenge" -> startChallenge(args)
                "record_challenge_checkin" -> challengeCheckIn(args)
                "get_challenge_progress" -> challengeProgress()
                "pause_challenge" -> pauseChallenge(args)
                else -> AgentToolResult(false, "Unknown tool: $toolName")
            }
        } catch (error: Exception) {
            AgentToolResult(false, error.message ?: "Tool failed")
        }
    }

    private fun parseArgs(raw: String): JsonObject {
        if (raw.isBlank()) return JsonObject()
        @Suppress("DEPRECATION")
        val element = JsonParser().parse(raw)
        return if (element.isJsonObject) element.asJsonObject else JsonObject()
    }

    private suspend fun getTasks(args: JsonObject): AgentToolResult {
        var tasks = db.taskDao().getAllTasks()
        if (args.has("completed")) {
            val completed = args.get("completed").asBoolean
            tasks = tasks.filter { it.isCompleted == completed }
        }
        if (args.has("date")) {
            val key = args.get("date").asString
            tasks = tasks.filter { task ->
                task.selectedDate?.let { dayFormat.format(it) == key } == true
            }
        }
        val data = JsonObject()
        data.add("tasks", gson.toJsonTree(tasks.map { taskSummary(it) }))
        return AgentToolResult(true, "Found ${tasks.size} task(s)", data)
    }

    private suspend fun createTask(args: JsonObject): AgentToolResult {
        val name = args.string("name")?.trim().orEmpty()
        if (name.isBlank()) return AgentToolResult(false, "Task name is required")
        val date = parseDay(args.string("date")) ?: Date()
        val start = combine(date, args.string("start_time"))
        val end = combine(date, args.string("end_time"))
        val task = Task(
            name = name,
            description = args.string("description").orEmpty(),
            startTime = start,
            endTime = end,
            alertEnabled = args.bool("alert_enabled") ?: false,
            selectedDate = date,
            reminderTime = if (args.bool("alert_enabled") == true) start else null,
            reminderDuration = 0,
            reminderType = null,
            isCompleted = false,
            category = args.string("category") ?: Task.CATEGORY_PRODUCTIVITY,
            onTimetable = false
        )
        val id = db.taskDao().insertTask(task).toInt()
        if (task.alertEnabled) {
            TaskReminders.sync(context, task.copy(id = id), name)
        }
        return AgentToolResult(true, "Created task #$id: $name", jsonOf("task_id" to id))
    }

    private suspend fun completeTask(args: JsonObject): AgentToolResult {
        val id = args.int("task_id") ?: return AgentToolResult(false, "task_id required")
        val completed = args.bool("completed") ?: true
        val task = db.taskDao().getTaskById(id) ?: return AgentToolResult(false, "Task not found")
        val updated = task.copy(isCompleted = completed)
        db.taskDao().updateTask(updated)
        TaskReminders.sync(context, updated, task.name)
        return AgentToolResult(true, "Task #$id marked ${if (completed) "complete" else "incomplete"}")
    }

    private suspend fun deleteTask(args: JsonObject): AgentToolResult {
        val id = args.int("task_id") ?: return AgentToolResult(false, "task_id required")
        val task = db.taskDao().getTaskById(id) ?: return AgentToolResult(false, "Task not found")
        TaskReminders.cancel(context, task.id, task.name)
        db.taskDao().deleteTaskById(id)
        return AgentToolResult(true, "Deleted task #$id")
    }

    private suspend fun scheduleTask(args: JsonObject): AgentToolResult {
        val id = args.int("task_id") ?: return AgentToolResult(false, "task_id required")
        val date = parseDay(args.string("date")) ?: return AgentToolResult(false, "date required")
        val start = combine(date, args.string("start_time"))
            ?: return AgentToolResult(false, "start_time required")
        val end = combine(date, args.string("end_time"))
            ?: return AgentToolResult(false, "end_time required")
        val task = db.taskDao().getTaskById(id) ?: return AgentToolResult(false, "Task not found")
        val dayKey = TaskSchedulingRules.dayKey(date)
        val startMin = TaskSchedulingRules.minutesOf(start)!!
        val endMin = TaskSchedulingRules.minutesOf(end)!!
        if (endMin <= startMin) return AgentToolResult(false, "end_time must be after start_time")
        TimetableRoomStore.ensureMigrated(context, db.timeTableDao())
        val events = TimetableRoomStore.load(db.timeTableDao())
            .filter { TimetableWeeks.occursOn(it.repeatsWeekly, it.dayKey, dayKey) }
            .map { TaskSchedulingRules.Interval(it.start, it.end) }
        val scheduled = db.taskDao().getAllTasks().filter { TaskSchedulingRules.isScheduled(it) }
        if (TaskSchedulingRules.hasConflict(dayKey, startMin, endMin, events, scheduled, id)) {
            return AgentToolResult(false, "That slot conflicts with another event or scheduled task")
        }
        val updated = task.copy(
            selectedDate = date,
            startTime = start,
            endTime = end,
            onTimetable = true,
            reminderTime = if (task.alertEnabled) start else task.reminderTime
        )
        db.taskDao().updateTask(updated)
        TaskReminders.sync(context, updated, task.name)
        return AgentToolResult(true, "Scheduled task #$id on $dayKey")
    }

    private suspend fun unscheduleTask(args: JsonObject): AgentToolResult {
        val id = args.int("task_id") ?: return AgentToolResult(false, "task_id required")
        val task = db.taskDao().getTaskById(id) ?: return AgentToolResult(false, "Task not found")
        val updated = task.copy(onTimetable = false)
        db.taskDao().updateTask(updated)
        return AgentToolResult(true, "Removed task #$id from schedule")
    }

    private suspend fun getSchedule(args: JsonObject): AgentToolResult {
        val dayKey = args.string("date") ?: today()
        TimetableRoomStore.ensureMigrated(context, db.timeTableDao())
        val events = TimetableRoomStore.load(db.timeTableDao())
            .filter { TimetableWeeks.occursOn(it.repeatsWeekly, it.dayKey, dayKey) }
            .map {
                mapOf(
                    "title" to it.title,
                    "start" to it.start,
                    "end" to it.end,
                    "category" to it.category,
                    "repeatsWeekly" to it.repeatsWeekly
                )
            }
        val tasks = db.taskDao().getAllTasks()
            .filter { TaskSchedulingRules.isScheduled(it) && TaskSchedulingRules.dayKey(it.selectedDate!!) == dayKey }
            .map { taskSummary(it) }
        val data = JsonObject()
        data.add("events", gson.toJsonTree(events))
        data.add("scheduled_tasks", gson.toJsonTree(tasks))
        return AgentToolResult(true, "Schedule for $dayKey", data)
    }

    private suspend fun getAvailableSlots(args: JsonObject): AgentToolResult {
        val dayKey = args.string("date") ?: today()
        val duration = args.int("duration_minutes") ?: 60
        TimetableRoomStore.ensureMigrated(context, db.timeTableDao())
        val events = TimetableRoomStore.load(db.timeTableDao())
            .filter { TimetableWeeks.occursOn(it.repeatsWeekly, it.dayKey, dayKey) }
            .map { TaskSchedulingRules.Interval(it.start, it.end) }
        val scheduled = db.taskDao().getAllTasks().filter { TaskSchedulingRules.isScheduled(it) }
        val suggestions = TaskSchedulingRules.suggestSlots(
            dayKey = dayKey,
            durationMinutes = duration,
            dayStartMinute = 8 * 60,
            dayEndMinute = 21 * 60,
            eventIntervals = events,
            scheduledTasks = scheduled
        )
        val data = JsonObject()
        data.add("slots", gson.toJsonTree(suggestions.map {
            mapOf("start_minute" to it.startMinute, "end_minute" to it.endMinute)
        }))
        return AgentToolResult(true, "Found ${suggestions.size} free slot(s)", data)
    }

    private suspend fun createSchedule(args: JsonObject): AgentToolResult {
        val title = args.string("title")?.trim().orEmpty()
        if (title.isBlank()) return AgentToolResult(false, "title required")
        val dayKey = args.string("date") ?: today()
        val start = args.int("start_minute") ?: return AgentToolResult(false, "start_minute required")
        val end = args.int("end_minute") ?: return AgentToolResult(false, "end_minute required")
        if (end <= start) return AgentToolResult(false, "end must be after start")
        TimetableRoomStore.ensureMigrated(context, db.timeTableDao())
        val current = TimetableRoomStore.load(db.timeTableDao()).toMutableList()
        current += TimetableRoomStore.Slot(
            id = 0L,
            title = title,
            start = start,
            end = end,
            dayKey = dayKey,
            category = args.string("category") ?: "study",
            note = args.string("note").orEmpty(),
            done = false,
            colorIndex = 0,
            notificationsEnabled = false,
            repeatsWeekly = args.bool("repeats_weekly") ?: false,
            doneOn = ""
        )
        TimetableRoomStore.save(db.timeTableDao(), current)
        return AgentToolResult(true, "Saved schedule event \"$title\" on $dayKey")
    }

    private suspend fun getReminders(): AgentToolResult {
        val now = System.currentTimeMillis()
        val upcoming = db.taskDao().getAllTasks()
            .filter { it.alertEnabled && it.reminderTime != null && (it.reminderTime?.time ?: 0L) >= now }
            .sortedBy { it.reminderTime?.time ?: Long.MAX_VALUE }
            .map { taskSummary(it) }
        val data = JsonObject()
        data.add("reminders", gson.toJsonTree(upcoming))
        return AgentToolResult(true, "${upcoming.size} upcoming reminder(s)", data)
    }

    private suspend fun createReminder(args: JsonObject): AgentToolResult {
        val id = args.int("task_id") ?: return AgentToolResult(false, "task_id required")
        val whenAt = parseDateTime(args.string("reminder_time"))
            ?: return AgentToolResult(false, "reminder_time required")
        val task = db.taskDao().getTaskById(id) ?: return AgentToolResult(false, "Task not found")
        val updated = task.copy(alertEnabled = true, reminderTime = whenAt, reminderType = task.reminderType ?: "Notification")
        db.taskDao().updateTask(updated)
        TaskReminders.sync(context, updated, task.name)
        return AgentToolResult(true, "Reminder set for task #$id")
    }

    private suspend fun cancelReminder(args: JsonObject): AgentToolResult {
        val id = args.int("task_id") ?: return AgentToolResult(false, "task_id required")
        val task = db.taskDao().getTaskById(id) ?: return AgentToolResult(false, "Task not found")
        val updated = task.copy(alertEnabled = false, reminderTime = null)
        db.taskDao().updateTask(updated)
        TaskReminders.cancel(context, task.id, task.name)
        return AgentToolResult(true, "Reminder cancelled for task #$id")
    }

    private suspend fun getSteps(): AgentToolResult {
        val app = context.applicationContext as? MyApp
            ?: return AgentToolResult(false, "Steps unavailable")
        val helper = app.stepCounterHelper
        if (!helper.isStepCounterAvailable()) {
            return AgentToolResult(false, "This device has no step sensor")
        }
        val record = db.fitnessDao().getStepsByDate(today())
        val live = helper.stepCount.value ?: 0
        val steps = record?.steps ?: live
        return AgentToolResult(true, "Today's steps: $steps", jsonOf("steps" to steps))
    }

    private suspend fun getWorkouts(args: JsonObject): AgentToolResult {
        val limit = args.int("limit") ?: 10
        val workouts = db.fitnessDao().getAllWorkouts(limit)
        val data = JsonObject()
        data.add(
            "workouts",
            gson.toJsonTree(
                workouts.map {
                    mapOf(
                        "id" to it.id,
                        "type" to it.workoutType,
                        "name" to it.exerciseName,
                        "minutes" to it.durationMinutes,
                        "date" to it.dateString,
                        "calories" to it.caloriesBurned
                    )
                }
            )
        )
        return AgentToolResult(true, "${workouts.size} workout(s)", data)
    }

    private suspend fun recordWorkout(args: JsonObject): AgentToolResult {
        val name = args.string("name")?.trim().orEmpty()
        if (name.isBlank()) return AgentToolResult(false, "name required")
        val date = args.string("date") ?: today()
        val workout = Workout(
            workoutType = "General",
            exerciseName = name,
            durationMinutes = args.int("duration_minutes") ?: 0,
            sets = null,
            reps = null,
            distanceKm = null,
            caloriesBurned = args.int("calories"),
            notes = null,
            date = Date(),
            dateString = date
        )
        val id = db.fitnessDao().insertWorkout(workout)
        return AgentToolResult(true, "Recorded workout #$id", jsonOf("workout_id" to id))
    }

    private suspend fun getWater(args: JsonObject): AgentToolResult {
        val date = args.string("date") ?: today()
        val total = db.waterIntakeDao().getTotalWaterByDate(date) ?: 0.0
        val settings = db.waterIntakeSettingsDao().getSettings()
        val goal = settings?.dailyGoal ?: 2000.0
        return AgentToolResult(
            true,
            "Water on $date: ${total.toInt()} ml / ${goal.toInt()} ml goal",
            jsonOf("total_ml" to total, "goal_ml" to goal, "date" to date)
        )
    }

    private suspend fun recordWater(args: JsonObject): AgentToolResult {
        val amount = args.double("amount_ml") ?: return AgentToolResult(false, "amount_ml required")
        if (amount <= 0) return AgentToolResult(false, "amount_ml must be positive")
        val date = args.string("date") ?: today()
        db.waterIntakeDao().insertWaterIntake(
            WaterIntake(amount = amount, timestamp = Date(), dateString = date)
        )
        val total = db.waterIntakeDao().getTotalWaterByDate(date) ?: amount
        challenges.syncWaterProgress(date, total)
        return AgentToolResult(true, "Logged ${amount.toInt()} ml water", jsonOf("total_ml" to total))
    }

    private suspend fun getNutrition(args: JsonObject): AgentToolResult {
        val date = args.string("date") ?: today()
        val rows = db.fitnessDao().getDailyNutritionForDate(date)
        return if (rows.isEmpty()) {
            AgentToolResult(true, "No nutrition logged for $date")
        } else {
            val data = JsonObject()
            data.add("nutrition", gson.toJsonTree(rows))
            AgentToolResult(true, "Nutrition for $date (${rows.size} entr${if (rows.size == 1) "y" else "ies"})", data)
        }
    }

    private suspend fun getSleep(args: JsonObject): AgentToolResult {
        val limit = args.int("limit") ?: 7
        val rows = db.fitnessDao().getSleepHistory("1970-01-01", limit)
        val data = JsonObject()
        data.add(
            "sleep",
            gson.toJsonTree(
                rows.map {
                    mapOf(
                        "date" to it.dateString,
                        "hours" to it.sleepHours,
                        "quality" to it.sleepQuality
                    )
                }
            )
        )
        return AgentToolResult(true, "${rows.size} sleep record(s)", data)
    }

    private suspend fun updateSleep(args: JsonObject): AgentToolResult {
        val date = args.string("date") ?: return AgentToolResult(false, "date required")
        val hours = args.double("hours") ?: return AgentToolResult(false, "hours required")
        val qualityRaw = args.string("quality")?.toIntOrNull() ?: args.int("quality") ?: 5
        db.fitnessDao().deleteSleepByDate(date)
        val id = db.fitnessDao().insertSleepRecord(
            SleepRecord(
                dateString = date,
                sleepHours = hours,
                sleepQuality = qualityRaw.coerceIn(1, 10),
                bedTime = null,
                wakeTime = null,
                timestamp = Date()
            )
        )
        return AgentToolResult(true, "Saved sleep for $date", jsonOf("sleep_id" to id))
    }

    private suspend fun getHabits(): AgentToolResult {
        val habits = db.fitnessDao().getAllHabits()
        val data = JsonObject()
        data.add("habits", gson.toJsonTree(habits))
        return AgentToolResult(true, "${habits.size} habit(s)", data)
    }

    private suspend fun createHabit(args: JsonObject): AgentToolResult {
        val name = args.string("name")?.trim().orEmpty()
        if (name.isBlank()) return AgentToolResult(false, "name required")
        val id = db.fitnessDao().insertHabit(
            Habit(
                name = name,
                icon = null,
                targetFrequency = args.int("target_frequency") ?: 7,
                currentStreak = 0,
                bestStreak = 0,
                lastCompletedDate = null
            )
        )
        return AgentToolResult(true, "Created habit #$id", jsonOf("habit_id" to id))
    }

    private suspend fun recordHabit(args: JsonObject): AgentToolResult {
        val habitId = args.int("habit_id")?.toLong()
            ?: return AgentToolResult(false, "habit_id required")
        val completed = args.bool("completed") ?: true
        val date = args.string("date") ?: today()
        val existing = db.fitnessDao().getLogByHabitAndDate(habitId, date)
        if (existing != null) {
            db.fitnessDao().insertHabitLog(existing.copy(isCompleted = completed, timestamp = Date()))
        } else {
            db.fitnessDao().insertHabitLog(
                HabitLog(
                    habitId = habitId,
                    dateString = date,
                    isCompleted = completed,
                    note = null,
                    timestamp = Date()
                )
            )
        }
        challenges.syncHabitProgress(habitId, date, completed)
        return AgentToolResult(true, "Habit #$habitId updated for $date")
    }

    private suspend fun getChallengeLibrary(args: JsonObject): AgentToolResult {
        var items = challenges.getLibrary()
        args.string("category")?.let { cat ->
            items = items.filter { it.template.category.equals(cat, ignoreCase = true) }
        }
        val data = JsonObject()
        data.add("challenges", gson.toJsonTree(items.map {
            mapOf(
                "id" to it.template.id,
                "title" to it.template.title,
                "category" to it.template.category,
                "durationDays" to it.template.durationDays,
                "difficulty" to it.template.difficulty,
                "ongoingId" to it.ongoingChallengeId
            )
        }))
        return AgentToolResult(true, "${items.size} challenge(s)", data)
    }

    private suspend fun startChallenge(args: JsonObject): AgentToolResult {
        val templateId = args.string("template_id")
            ?: return AgentToolResult(false, "template_id required")
        val id = challenges.startChallenge(
            templateId = templateId,
            targetValue = args.double("target_value"),
            createHabit = args.bool("create_linked_habit") ?: false
        ) ?: return AgentToolResult(false, "Challenge template not found")
        return AgentToolResult(true, "Started challenge #$id", jsonOf("user_challenge_id" to id))
    }

    private suspend fun challengeCheckIn(args: JsonObject): AgentToolResult {
        val id = args.int("user_challenge_id")?.toLong()
            ?: return AgentToolResult(false, "user_challenge_id required")
        val completed = args.bool("completed") ?: true
        val ok = challenges.recordManualCheckIn(id, completed, args.string("note"))
        return if (ok) AgentToolResult(true, "Check-in saved")
        else AgentToolResult(false, "Could not save check-in")
    }

    private suspend fun challengeProgress(): AgentToolResult {
        val active = challenges.getActiveChallenges()
        val data = JsonObject()
        data.add("active", gson.toJsonTree(active.map {
            mapOf(
                "id" to it.challenge.id,
                "title" to it.challenge.title,
                "day" to it.currentDay,
                "duration" to it.challenge.durationDays,
                "progressPercent" to it.progressPercent,
                "streak" to it.streak,
                "status" to it.challenge.status
            )
        }))
        return AgentToolResult(true, "${active.size} active challenge(s)", data)
    }

    private suspend fun pauseChallenge(args: JsonObject): AgentToolResult {
        val id = args.int("user_challenge_id")?.toLong()
            ?: return AgentToolResult(false, "user_challenge_id required")
        val ok = challenges.pause(id)
        return if (ok) {
            AgentToolResult(true, "Paused challenge #$id", jsonOf("status" to ChallengeStatus.PAUSED))
        } else {
            AgentToolResult(false, "Challenge could not be paused")
        }
    }

    private fun taskSummary(task: Task): Map<String, Any?> {
        return mapOf(
            "id" to task.id,
            "name" to task.name,
            "completed" to task.isCompleted,
            "category" to task.category,
            "date" to task.selectedDate?.let { dayFormat.format(it) },
            "onTimetable" to task.onTimetable,
            "reminder" to task.reminderTime?.let { it.time }
        )
    }

    private fun previewTitle(tool: String, args: JsonObject): String {
        return when (tool) {
            "create_task_draft" -> "Create task"
            "delete_task" -> "Delete task"
            "schedule_task" -> "Schedule task"
            "create_schedule_draft" -> "Add schedule event"
            "start_challenge" -> "Start challenge"
            "record_workout" -> "Record workout"
            "create_habit" -> "Create habit"
            else -> tool.replace('_', ' ')
        }
    }

    private fun previewSummary(tool: String, args: JsonObject): String {
        return args.entrySet().joinToString("\n") { "${it.key}: ${it.value}" }
            .ifBlank { "Confirm $tool" }
    }

    private fun today(): String = dayFormat.format(Date())

    private fun parseDay(raw: String?): Date? {
        if (raw.isNullOrBlank()) return null
        return runCatching { dayFormat.parse(raw) }.getOrNull()
    }

    private fun parseDateTime(raw: String?): Date? {
        if (raw.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).parse(raw)
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun combine(day: Date, hhmm: String?): Date? {
        if (hhmm.isNullOrBlank()) return null
        val parts = hhmm.split(":")
        if (parts.size < 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = day
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    private fun JsonObject.string(key: String): String? =
        if (has(key) && !get(key).isJsonNull) get(key).asString else null

    private fun JsonObject.int(key: String): Int? =
        if (has(key) && !get(key).isJsonNull) get(key).asInt else null

    private fun JsonObject.double(key: String): Double? =
        if (has(key) && !get(key).isJsonNull) get(key).asDouble else null

    private fun JsonObject.bool(key: String): Boolean? =
        if (has(key) && !get(key).isJsonNull) get(key).asBoolean else null

    private fun jsonOf(vararg pairs: Pair<String, Any?>): JsonObject {
        val obj = JsonObject()
        pairs.forEach { (k, v) ->
            when (v) {
                null -> obj.add(k, null)
                is Number -> obj.addProperty(k, v)
                is Boolean -> obj.addProperty(k, v)
                else -> obj.addProperty(k, v.toString())
            }
        }
        return obj
    }

    companion object {
        fun newDraftVersion(): String = UUID.randomUUID().toString()
    }
}
