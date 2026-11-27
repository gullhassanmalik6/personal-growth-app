package com.ghm.personalgrowth

import com.ghm.personalgrowth.utils.TaskReminderRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskReminderRulesTest {
    @Test
    fun alarmRequestCodeUsesTaskId() {
        assertEquals(42, TaskReminderRules.alarmRequestCode(42))
        assertNotEquals(
            TaskReminderRules.alarmRequestCode(7),
            TaskReminderRules.legacyRequestCode("Morning workout")
        )
    }

    @Test
    fun legacyRequestCodeStaysStableForTheSameName() {
        assertEquals(
            TaskReminderRules.legacyRequestCode("Read"),
            TaskReminderRules.legacyRequestCode("Read")
        )
        assertNotEquals(
            TaskReminderRules.legacyRequestCode("Read"),
            TaskReminderRules.legacyRequestCode("Read later")
        )
    }

    @Test
    fun schedulesOnlyAnEnabledIncompleteFutureReminder() {
        val now = 1_000_000L
        assertTrue(TaskReminderRules.shouldSchedule(true, false, now + 1, now))
        assertFalse(TaskReminderRules.shouldSchedule(false, false, now + 1, now))
        assertFalse(TaskReminderRules.shouldSchedule(true, true, now + 1, now))
        assertFalse(TaskReminderRules.shouldSchedule(true, false, now, now))
        assertFalse(TaskReminderRules.shouldSchedule(true, false, null, now))
    }

    @Test
    fun durationConvertsMinutesToMilliseconds() {
        assertEquals(120_000L, TaskReminderRules.durationMillis(2))
        assertEquals(0L, TaskReminderRules.durationMillis(0))
        assertEquals(0L, TaskReminderRules.durationMillis(-5))
    }
}
