package com.ghm.personalgrowth.api

import com.ghm.personalgrowth.model.EdamamResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface ProxyFoodApi {
    @GET("api/food")
    fun searchFood(@Query("ingr") food: String): Call<EdamamResponse>
}
