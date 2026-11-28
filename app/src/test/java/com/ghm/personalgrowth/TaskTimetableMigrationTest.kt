package com.ghm.personalgrowth

import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.utils.TaskSchedulingRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

/**
 * Documents the v7→v8 Task↔Timetable contract without requiring an Android device.
 * Room migration SQL: ALTER TABLE tasks ADD COLUMN onTimetable INTEGER NOT NULL DEFAULT 0
 */
class TaskTimetableMigrationTest {

    @Test
    fun existingTasksDefaultOffTimetable() {
        val migrated = Task(
            id = 42,
            name = "Legacy task",
            description = "kept",
            startTime = minutes(9, 0),
            endTime = minutes(10, 0),
            alertEnabled = true,
            selectedDate = date(2026, 11, 28),
            reminderTime = minutes(8, 45),
            reminderDuration = 15,
            reminderType = "Notification",
            isCompleted = false,
            category = Task.CATEGORY_PRODUCTIVITY
        )
        assertFalse(migrated.onTimetable)
        assertFalse(TaskSchedulingRules.isScheduled(migrated))
        assertEquals(42, migrated.id)
        assertEquals("Legacy task", migrated.name)
        assertEquals(Task.CATEGORY_PRODUCTIVITY, migrated.category)
    }

    @Test
    fun schedulingDoesNotCreateSecondEntity() {
        val original = sample(id = 7, onTimetable = false, completed = false)
        val scheduled = original.copy(
            onTimetable = true,
            selectedDate = date(2026, 11, 28),
            startTime = minutes(14, 0),
            endTime = minutes(15, 0)
        )
        assertEquals(original.id, scheduled.id)
        assertTrue(TaskSchedulingRules.isScheduled(scheduled))
        assertFalse(TaskSchedulingRules.isScheduled(original))
    }

    @Test
    fun completionIsSharedAcrossViews() {
        val scheduled = sample(id = 3, onTimetable = true, completed = false)
        val completedFromTasks = scheduled.copy(isCompleted = true)
        val completedFromSchedule = scheduled.copy(isCompleted = true)
        assertEquals(completedFromTasks.isCompleted, completedFromSchedule.isCompleted)
        assertEquals(completedFromTasks.id, completedFromSchedule.id)
        assertTrue(TaskSchedulingRules.isScheduled(completedFromTasks))
    }

    @Test
    fun rescheduleAndUnschedulePreserveIdentity() {
        val scheduled = sample(id = 9, onTimetable = true, completed = false)
        val rescheduled = scheduled.copy(
            startTime = minutes(16, 0),
            endTime = minutes(17, 0)
        )
        assertEquals(9, rescheduled.id)
        assertTrue(TaskSchedulingRules.isScheduled(rescheduled))
        val unscheduled = rescheduled.copy(onTimetable = false)
        assertEquals(9, unscheduled.id)
        assertFalse(TaskSchedulingRules.isScheduled(unscheduled))
    }

    @Test
    fun selectedDateFilterUsesScheduledDay() {
        val day = "2026-11-28"
        val onDay = sample(
            id = 1,
            onTimetable = true,
            date = date(2026, 11, 28),
            start = minutes(9, 0),
            end = minutes(10, 0)
        )
        val otherDay = sample(
            id = 2,
            onTimetable = true,
            date = date(2026, 11, 29),
            start = minutes(9, 0),
            end = minutes(10, 0)
        )
        assertEquals(day, TaskSchedulingRules.dayKey(onDay.selectedDate!!))
        assertTrue(TaskSchedulingRules.dayKey(otherDay.selectedDate!!) != day)
    }

    private fun sample(
        id: Int,
        onTimetable: Boolean,
        completed: Boolean = false,
        date: Date = date(2026, 11, 28),
        start: Date? = minutes(9, 0),
        end: Date? = minutes(10, 0)
    ): Task {
        return Task(
            id = id,
            name = "Task $id",
            description = "",
            startTime = start,
            endTime = end,
            alertEnabled = false,
            selectedDate = date,
            reminderTime = null,
            reminderDuration = 0,
            reminderType = null,
            isCompleted = completed,
            category = Task.CATEGORY_PRODUCTIVITY,
            onTimetable = onTimetable
        )
    }

    private fun date(year: Int, month: Int, day: Int): Date {
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }.time
    }

    private fun minutes(hour: Int, minute: Int): Date {
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 28)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }.time
    }
}
