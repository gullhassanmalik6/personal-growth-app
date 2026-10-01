package com.ghm.personalgrowth.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {
    private const val ZEN_QUOTES_BASE_URL = "https://zenquotes.io/api/"
    private const val PEXELS_BASE_URL = "https://api.pexels.com/"

    val zenQuotesApi: ZenQuotesApi by lazy {
        Retrofit.Builder()
            .baseUrl(ZEN_QUOTES_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ZenQuotesApi::class.java)
    }

    val pexelsApi: PexelsApi by lazy {
        Retrofit.Builder()
            .baseUrl(PEXELS_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PexelsApi::class.java)
    }
}
