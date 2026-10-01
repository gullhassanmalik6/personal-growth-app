package com.ghm.personalgrowth.api

import com.ghm.personalgrowth.model.EdamamResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface EdamamApi {
    @GET("api/food-database/v2/parser")
    fun getFoodData(
        @Query("ingr") food: String,
        @Query("app_id") appId: String,
        @Query("app_key") appKey: String
    ): Call<EdamamResponse>
}

