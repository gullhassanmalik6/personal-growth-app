package com.ghm.personalgrowth.Repository

import com.ghm.personalgrowth.api.RetrofitInstanceRda
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.model.EdamamResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FoodRepository {

    fun getFoodData(
        foodName: String,
        appId: String = ApiConfig.EDAMAM_APP_ID,
        appKey: String = ApiConfig.EDAMAM_APP_KEY,
        onResult: (EdamamResponse?) -> Unit
    ) {
        val call = if (ApiConfig.hasAiProxy()) {
            RetrofitInstanceRda.proxyFoodApi.searchFood(foodName)
        } else {
            RetrofitInstanceRda.edamamApi.getFoodData(
                food = foodName,
                appId = appId,
                appKey = appKey
            )
        }

        call.enqueue(object : Callback<EdamamResponse> {
            override fun onResponse(call: Call<EdamamResponse>, response: Response<EdamamResponse>) {
                onResult(if (response.isSuccessful) response.body() else null)
            }

            override fun onFailure(call: Call<EdamamResponse>, t: Throwable) {
                onResult(null)
            }
        })
    }
}
