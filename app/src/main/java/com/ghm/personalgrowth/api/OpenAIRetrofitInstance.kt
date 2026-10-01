package com.ghm.personalgrowth.api

import com.ghm.personalgrowth.BuildConfig
import com.ghm.personalgrowth.network.OpenAiService
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object OpenAIRetrofitInstance {
    private const val BASE_URL = "https://api.openai.com/"

    private val authInterceptor = Interceptor { chain ->
        val key = BuildConfig.OPENAI_API_KEY
        val builder = chain.request().newBuilder()
            .header("Content-Type", "application/json")
        if (key.isNotBlank()) {
            builder.header("Authorization", "Bearer $key")
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Never log request/response bodies in release (may contain health prompts)
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    val openAIService: OpenAiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenAiService::class.java)
    }
}
