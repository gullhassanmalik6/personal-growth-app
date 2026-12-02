package com.ghm.personalgrowth.agent

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

data class AgentTurnRequest(
    @SerializedName("messages") val messages: List<AgentChatMessage>,
    @SerializedName("enabled_modules") val enabledModules: List<String>,
    @SerializedName("locale") val locale: String? = null,
    @SerializedName("app_context") val appContext: String? = null
)

data class AgentChatMessage(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String? = null,
    @SerializedName("tool_calls") val toolCalls: List<AgentToolCall>? = null,
    @SerializedName("tool_call_id") val toolCallId: String? = null,
    @SerializedName("name") val name: String? = null
)

data class AgentToolCall(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String = "function",
    @SerializedName("function") val function: AgentFunctionCall
)

data class AgentFunctionCall(
    @SerializedName("name") val name: String,
    @SerializedName("arguments") val arguments: String
)

data class AgentTurnResponse(
    @SerializedName("message") val message: AgentChatMessage?,
    @SerializedName("finish_reason") val finishReason: String? = null,
    @SerializedName("model") val model: String? = null,
    @SerializedName("error") val error: String? = null
)

data class AgentUiMessage(
    val id: String,
    val role: String,
    val text: String,
    val pendingApproval: AgentPendingAction? = null
)

data class AgentPendingAction(
    val draftVersion: String,
    val toolCall: AgentToolCall,
    val title: String,
    val summary: String,
    val risk: AgentRisk
)

data class AgentToolResult(
    val ok: Boolean,
    val message: String,
    val data: JsonObject? = null,
    val needsConfirmation: Boolean = false,
    val previewTitle: String? = null,
    val previewSummary: String? = null
) {
    fun toJsonElement(): JsonElement {
        val obj = JsonObject()
        obj.addProperty("ok", ok)
        obj.addProperty("message", message)
        if (data != null) obj.add("data", data)
        return obj
    }
}
