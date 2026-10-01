package com.ghm.personalgrowth.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstanceRda {
    private const val EDAMAM_BASE_URL = "https://api.edamam.com/"

    val edamamApi: EdamamApi by lazy {
        Retrofit.Builder()
            .baseUrl(EDAMAM_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EdamamApi::class.java)
    }
}
