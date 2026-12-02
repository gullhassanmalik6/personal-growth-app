package com.ghm.personalgrowth

import com.ghm.personalgrowth.agent.AgentRisk
import com.ghm.personalgrowth.agent.AgentToolRisk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentToolRiskTest {

    @Test
    fun readsAreLowRiskAndSkipConfirmation() {
        assertEquals(AgentRisk.LOW, AgentToolRisk.riskOf("get_tasks"))
        assertFalse(AgentToolRisk.requiresConfirmation("get_schedule_for_date"))
        assertFalse(AgentToolRisk.requiresConfirmation("get_challenge_progress"))
    }

    @Test
    fun writesNeedConfirmation() {
        assertEquals(AgentRisk.MEDIUM, AgentToolRisk.riskOf("create_task_draft"))
        assertTrue(AgentToolRisk.requiresConfirmation("schedule_task"))
        assertTrue(AgentToolRisk.requiresConfirmation("start_challenge"))
    }

    @Test
    fun deletesAreHighRisk() {
        assertEquals(AgentRisk.HIGH, AgentToolRisk.riskOf("delete_task"))
        assertTrue(AgentToolRisk.requiresConfirmation("delete_task"))
    }
}
