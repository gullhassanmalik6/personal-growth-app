package com.ghm.personalgrowth.agent

enum class AgentRisk {
    LOW,
    MEDIUM,
    HIGH
}

object AgentToolRisk {
    fun riskOf(toolName: String): AgentRisk {
        return when (toolName) {
            "get_tasks",
            "get_schedule_for_date",
            "get_available_slots",
            "get_reminders",
            "get_steps_summary",
            "get_workout_data",
            "get_water_intake",
            "get_nutrition_summary",
            "get_sleep_data",
            "get_habits",
            "get_challenge_library",
            "get_challenge_progress" -> AgentRisk.LOW

            "delete_task" -> AgentRisk.HIGH

            "create_task_draft",
            "complete_task",
            "schedule_task",
            "unschedule_task",
            "create_schedule_draft",
            "create_reminder",
            "cancel_reminder",
            "record_workout",
            "record_water_intake",
            "update_sleep_record",
            "create_habit",
            "record_habit_completion",
            "start_challenge",
            "record_challenge_checkin",
            "pause_challenge" -> AgentRisk.MEDIUM

            else -> AgentRisk.MEDIUM
        }
    }

    fun requiresConfirmation(toolName: String): Boolean {
        return riskOf(toolName) != AgentRisk.LOW
    }
}
