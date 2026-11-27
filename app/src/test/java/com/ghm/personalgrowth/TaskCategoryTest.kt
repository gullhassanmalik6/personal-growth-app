package com.ghm.personalgrowth

import com.ghm.personalgrowth.Database.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskCategoryTest {

    @Test
    fun defaultCategoryIsProductivity() {
        val task = Task(
            name = "Plan week",
            description = "",
            startTime = null,
            endTime = null,
            alertEnabled = false,
            selectedDate = null,
            reminderTime = null,
            reminderDuration = 0L,
            reminderType = null
        )
        assertEquals(Task.CATEGORY_PRODUCTIVITY, task.category)
    }

    @Test
    fun allCategoriesAreUniqueAndNonBlank() {
        assertTrue(Task.ALL_CATEGORIES.isNotEmpty())
        assertEquals(Task.ALL_CATEGORIES.size, Task.ALL_CATEGORIES.toSet().size)
        Task.ALL_CATEGORIES.forEach { key ->
            assertTrue(key.isNotBlank())
        }
    }

    @Test
    fun copyPreservesCategoryAndCompletion() {
        val task = Task(
            id = 3,
            name = "Run",
            description = "Easy jog",
            startTime = null,
            endTime = null,
            alertEnabled = true,
            selectedDate = null,
            reminderTime = null,
            reminderDuration = 5L,
            reminderType = "Text",
            isCompleted = true,
            category = Task.CATEGORY_HEALTH
        )
        val edited = task.copy(name = "Run park")
        assertEquals(Task.CATEGORY_HEALTH, edited.category)
        assertTrue(edited.isCompleted)
        assertEquals("Run park", edited.name)
    }
}
