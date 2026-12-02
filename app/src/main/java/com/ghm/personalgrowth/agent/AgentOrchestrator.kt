package com.ghm.personalgrowth.agent

import android.content.Context
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.config.ApiConfig
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

/**
 * Runs an agent turn: model → optional tool calls → local execution / confirmation.
 */
class AgentOrchestrator(
    private val context: Context,
    private val db: FitnessDatabase
) {
    private val executor = AgentToolExecutor(context.applicationContext, db)
    private val gson = Gson()
    private val history = mutableListOf<AgentChatMessage>()

    fun sessionMessages(): List<AgentChatMessage> = history.toList()

    fun clearSession() {
        history.clear()
    }

    suspend fun sendUserMessage(
        text: String,
        locale: String = Locale.getDefault().language
    ): AgentTurnOutcome = withContext(Dispatchers.IO) {
        if (!ApiConfig.hasOpenAiKey()) {
            return@withContext AgentTurnOutcome.Error(
                "AI is not configured. Set AI_PROXY_BASE_URL or OPENAI_API_KEY."
            )
        }
        history += AgentChatMessage(role = "user", content = text.trim())
        runModelLoop(locale)
    }

    suspend fun approvePending(
        pending: AgentPendingAction,
        locale: String = Locale.getDefault().language
    ): AgentTurnOutcome = withContext(Dispatchers.IO) {
        if (pending.draftVersion.isBlank()) {
            return@withContext AgentTurnOutcome.Error("Stale approval ignored")
        }
        val result = executor.execute(
            toolName = pending.toolCall.function.name,
            argumentsJson = pending.toolCall.function.arguments,
            confirmed = true
        )
        history += AgentChatMessage(
            role = "tool",
            toolCallId = pending.toolCall.id,
            name = pending.toolCall.function.name,
            content = gson.toJson(result.toJsonElement())
        )
        if (!result.ok) {
            return@withContext AgentTurnOutcome.Message("Action failed: ${result.message}")
        }
        runModelLoop(locale)
    }

    fun cancelPending(pending: AgentPendingAction) {
        history += AgentChatMessage(
            role = "tool",
            toolCallId = pending.toolCall.id,
            name = pending.toolCall.function.name,
            content = gson.toJson(
                mapOf("ok" to false, "message" to "User cancelled this action")
            )
        )
    }

    private suspend fun runModelLoop(locale: String): AgentTurnOutcome {
        var guard = 0
        while (guard < 6) {
            guard++
            val response = try {
                AgentApi.service.turn(
                    AgentTurnRequest(
                        messages = history,
                        enabledModules = AgentAccess.enabledModules(context),
                        locale = locale,
                        appContext = buildAppContext()
                    )
                )
            } catch (error: Exception) {
                // Proxy agent endpoint missing — conversational fallback without tools.
                return try {
                    val reply = AgentApi.fallbackChat(
                        listOf(
                            AgentChatMessage(
                                role = "system",
                                content = "You are the Personal Growth AI Agent. Be helpful and concise. Tools are unavailable in fallback mode."
                            )
                        ) + history
                    )
                    history += AgentChatMessage(role = "assistant", content = reply)
                    AgentTurnOutcome.Message(reply.ifBlank { "I could not reach the AI service." })
                } catch (fallbackError: Exception) {
                    AgentTurnOutcome.Error(
                        error.message ?: fallbackError.message ?: "Network error"
                    )
                }
            }

            if (!response.error.isNullOrBlank()) {
                return AgentTurnOutcome.Error(response.error)
            }
            val message = response.message
                ?: return AgentTurnOutcome.Error("Empty agent response")

            history += message
            val toolCalls = message.toolCalls.orEmpty()
            if (toolCalls.isEmpty()) {
                val text = message.content?.trim().orEmpty()
                return AgentTurnOutcome.Message(text.ifBlank { "Done." })
            }

            val pending = mutableListOf<AgentPendingAction>()
            for (call in toolCalls) {
                val moduleOk = moduleAllows(call.function.name)
                if (!moduleOk) {
                    history += AgentChatMessage(
                        role = "tool",
                        toolCallId = call.id,
                        name = call.function.name,
                        content = gson.toJson(
                            mapOf(
                                "ok" to false,
                                "message" to "Module access denied for this tool. Enable it in AI Access settings."
                            )
                        )
                    )
                    continue
                }
                val preview = executor.execute(
                    toolName = call.function.name,
                    argumentsJson = call.function.arguments,
                    confirmed = false
                )
                if (preview.needsConfirmation) {
                    pending += AgentPendingAction(
                        draftVersion = AgentToolExecutor.newDraftVersion(),
                        toolCall = call,
                        title = preview.previewTitle ?: call.function.name,
                        summary = preview.previewSummary ?: preview.message,
                        risk = AgentToolRisk.riskOf(call.function.name)
                    )
                } else {
                    val result = executor.execute(
                        toolName = call.function.name,
                        argumentsJson = call.function.arguments,
                        confirmed = true
                    )
                    history += AgentChatMessage(
                        role = "tool",
                        toolCallId = call.id,
                        name = call.function.name,
                        content = gson.toJson(result.toJsonElement())
                    )
                }
            }
            if (pending.isNotEmpty()) {
                val text = message.content?.trim().orEmpty()
                return AgentTurnOutcome.NeedsApproval(
                    assistantText = text.ifBlank {
                        "I prepared ${pending.size} change(s). Review and approve to apply."
                    },
                    actions = pending
                )
            }
        }
        return AgentTurnOutcome.Error("Too many tool rounds — please simplify the request.")
    }

    private fun moduleAllows(toolName: String): Boolean {
        val enabled = AgentAccess.enabledModules(context).toSet()
        val required = when (toolName) {
            "get_tasks", "create_task_draft", "complete_task", "delete_task" -> "tasks"
            "schedule_task", "unschedule_task", "get_schedule_for_date",
            "get_available_slots", "create_schedule_draft" -> "plan"
            "get_reminders", "create_reminder", "cancel_reminder" -> "reminders"
            "get_workout_data", "record_workout" -> "fitness"
            "get_steps_summary" -> "steps"
            "get_nutrition_summary", "get_water_intake", "record_water_intake" -> "nutrition"
            "get_sleep_data", "update_sleep_record" -> "sleep"
            "get_habits", "create_habit", "record_habit_completion" -> "habits"
            "get_challenge_library", "start_challenge", "record_challenge_checkin",
            "get_challenge_progress", "pause_challenge" -> "challenges"
            else -> return true
        }
        // schedule_task is dual plan/tasks — allow if either enabled
        if (toolName == "schedule_task" || toolName == "unschedule_task") {
            return "plan" in enabled || "tasks" in enabled
        }
        return required in enabled
    }

    private suspend fun buildAppContext(): String {
        val tasks = db.taskDao().getAllTasks()
        val pending = tasks.count { !it.isCompleted }
        val activeChallenges = try {
            com.ghm.personalgrowth.challenges.ChallengeRepository(
                db.challengeDao(), db.fitnessDao(), db.waterIntakeDao()
            ).getActiveChallenges().size
        } catch (_: Exception) {
            0
        }
        return "pendingTasks=$pending; totalTasks=${tasks.size}; activeChallenges=$activeChallenges"
    }
}

sealed class AgentTurnOutcome {
    data class Message(val text: String) : AgentTurnOutcome()
    data class NeedsApproval(
        val assistantText: String,
        val actions: List<AgentPendingAction>
    ) : AgentTurnOutcome()
    data class Error(val text: String) : AgentTurnOutcome()
}
