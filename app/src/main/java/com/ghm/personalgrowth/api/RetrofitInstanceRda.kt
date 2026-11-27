package com.ghm.personalgrowth.api

import com.ghm.personalgrowth.config.ApiConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstanceRda {
    val edamamApi: EdamamApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.EDAMAM_PUBLIC_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EdamamApi::class.java)
    }

    val proxyFoodApi: ProxyFoodApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.openAiBaseUrl())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ProxyFoodApi::class.java)
    }
}
