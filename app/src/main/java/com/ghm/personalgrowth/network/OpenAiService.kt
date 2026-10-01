package com.ghm.personalgrowth.network

import com.ghm.personalgrowth.model.OpenAIRequest
import com.ghm.personalgrowth.model.OpenAIResponse
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

/**
 * OpenAI API Service Interface
 * 
 * API Key is loaded from BuildConfig (configured in build.gradle.kts)
 * Set your key in local.properties: OPENAI_API_KEY=your_key_here
 * 
 * Authorization header is added automatically via OkHttp interceptor
 * in OpenAIRetrofitInstance.kt
 */
interface OpenAiService {
    @Headers("Content-Type: application/json")
    @POST("v1/chat/completions")
    suspend fun getCompletion(@Body request: OpenAIRequest): OpenAIResponse
}
