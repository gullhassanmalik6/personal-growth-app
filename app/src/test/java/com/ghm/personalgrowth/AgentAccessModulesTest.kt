package com.ghm.personalgrowth

import com.ghm.personalgrowth.agent.AgentAccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentAccessModulesTest {

    @Test
    fun allExpectedModulesAreDefined() {
        val keys = AgentAccess.Module.entries.map { it.key }.toSet()
        assertTrue(keys.containsAll(
            listOf(
                "plan", "tasks", "reminders", "fitness", "steps",
                "nutrition", "sleep", "habits", "challenges"
            )
        ))
        assertEquals(9, keys.size)
    }
}
