package com.ghm.personalgrowth.agent

import com.ghm.personalgrowth.api.OpenAIRetrofitInstance
import com.ghm.personalgrowth.config.ApiConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

interface AgentService {
    @POST("v1/agent/turn")
    suspend fun turn(@Body request: AgentTurnRequest): AgentTurnResponse
}

object AgentApi {
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val builder = chain.request().newBuilder()
            if (ApiConfig.hasAiProxy() && ApiConfig.AI_PROXY_TOKEN.isNotBlank()) {
                builder.header("X-App-Token", ApiConfig.AI_PROXY_TOKEN)
            }
            chain.proceed(builder.build())
        }
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    val service: AgentService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.openAiBaseUrl())
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AgentService::class.java)
    }

    /**
     * Fallback when proxy agent endpoint is unavailable: use plain chat completions
     * without tools (read-only conversational replies).
     */
    suspend fun fallbackChat(messages: List<AgentChatMessage>): String {
        val openAi = OpenAIRetrofitInstance.openAIService
        val request = com.ghm.personalgrowth.model.OpenAIRequest(
            model = "gpt-4o-mini",
            messages = messages.map {
                com.ghm.personalgrowth.model.VisionMessage(
                    role = it.role,
                    content = it.content.orEmpty()
                )
            },
            temperature = 0.4,
            max_tokens = 700
        )
        val response = openAi.getCompletion(request)
        val content = response.choices.firstOrNull()?.message?.content
        return content as? String ?: content?.toString().orEmpty()
    }

    fun healthUrl(): String = ApiConfig.openAiBaseUrl().trimEnd('/') + "/health"

    suspend fun pingHealth(): Boolean {
        return try {
            val req = Request.Builder().url(healthUrl()).get().build()
            client.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }
}
