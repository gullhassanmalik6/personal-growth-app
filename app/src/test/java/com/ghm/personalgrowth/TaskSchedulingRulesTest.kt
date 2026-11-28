package com.ghm.personalgrowth

import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.utils.TaskSchedulingRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class TaskSchedulingRulesTest {

    @Test
    fun unscheduledTaskIsNotOnTimetable() {
        val task = sample(onTimetable = false)
        assertFalse(TaskSchedulingRules.isScheduled(task))
    }

    @Test
    fun scheduledTaskNeedsDateAndWindow() {
        val task = sample(onTimetable = true, start = minutes(9, 0), end = minutes(10, 0))
        assertTrue(TaskSchedulingRules.isScheduled(task))
    }

    @Test
    fun detectsOverlapWithEventsAndOtherTasks() {
        val day = "2026-11-28"
        val events = listOf(TaskSchedulingRules.Interval(9 * 60, 10 * 60))
        assertTrue(
            TaskSchedulingRules.hasConflict(
                dayKey = day,
                startMinute = 9 * 60 + 30,
                endMinute = 10 * 60 + 30,
                eventIntervals = events,
                scheduledTasks = emptyList()
            )
        )
        val other = sample(
            id = 2,
            onTimetable = true,
            date = date(2026, 11, 28),
            start = minutes(13, 0),
            end = minutes(14, 0)
        )
        assertTrue(
            TaskSchedulingRules.hasConflict(
                dayKey = day,
                startMinute = 13 * 60 + 15,
                endMinute = 13 * 60 + 45,
                eventIntervals = emptyList(),
                scheduledTasks = listOf(other),
                ignoreTaskId = 1
            )
        )
        assertFalse(
            TaskSchedulingRules.hasConflict(
                dayKey = day,
                startMinute = 11 * 60,
                endMinute = 12 * 60,
                eventIntervals = events,
                scheduledTasks = listOf(other),
                ignoreTaskId = 1
            )
        )
    }

    @Test
    fun suggestsFreeSlotsAroundBusyBlocks() {
        val day = "2026-11-28"
        val suggestions = TaskSchedulingRules.suggestSlots(
            dayKey = day,
            durationMinutes = 60,
            dayStartMinute = 9 * 60,
            dayEndMinute = 12 * 60,
            eventIntervals = listOf(TaskSchedulingRules.Interval(9 * 60, 10 * 60)),
            scheduledTasks = emptyList(),
            limit = 3
        )
        assertEquals(10 * 60, suggestions.first().startMinute)
        assertEquals(11 * 60, suggestions.first().endMinute)
    }

    @Test
    fun rescheduleIgnoresOwnSlotWhenCheckingConflicts() {
        val day = "2026-11-28"
        val existing = sample(
            id = 5,
            onTimetable = true,
            date = date(2026, 11, 28),
            start = minutes(9, 0),
            end = minutes(10, 0)
        )
        assertFalse(
            TaskSchedulingRules.hasConflict(
                dayKey = day,
                startMinute = 9 * 60,
                endMinute = 10 * 60,
                eventIntervals = emptyList(),
                scheduledTasks = listOf(existing),
                ignoreTaskId = 5
            )
        )
        assertTrue(
            TaskSchedulingRules.hasConflict(
                dayKey = day,
                startMinute = 9 * 60,
                endMinute = 10 * 60,
                eventIntervals = emptyList(),
                scheduledTasks = listOf(existing),
                ignoreTaskId = 0
            )
        )
    }

    @Test
    fun combineBuildsCorrectWindow() {
        val start = TaskSchedulingRules.combine("2026-11-28", 9 * 60 + 30)!!
        val end = TaskSchedulingRules.combine("2026-11-28", 10 * 60 + 45)!!
        assertEquals("2026-11-28", TaskSchedulingRules.dayKey(start))
        assertEquals(9 * 60 + 30, TaskSchedulingRules.minutesOf(start))
        assertEquals(10 * 60 + 45, TaskSchedulingRules.minutesOf(end))
    }

    private fun sample(
        id: Int = 1,
        onTimetable: Boolean = false,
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
            isCompleted = false,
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
