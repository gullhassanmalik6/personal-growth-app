package com.ghm.personalgrowth.Repository

import com.ghm.personalgrowth.api.RetrofitInstanceRda
import com.ghm.personalgrowth.model.EdamamResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FoodRepository {

        fun getFoodData(foodName: String, appId: String, appKey: String, onResult: (EdamamResponse?) -> Unit) {
            val call = RetrofitInstanceRda.edamamApi.getFoodData(food = foodName, appId = appId, appKey = appKey)

            call.enqueue(object : Callback<EdamamResponse> {
                override fun onResponse(call: Call<EdamamResponse>, response: Response<EdamamResponse>) {
                    if (response.isSuccessful) {
                        onResult(response.body())
                    } else {
                        onResult(null) // Handle the error case
                    }
                }

                override fun onFailure(call: Call<EdamamResponse>, t: Throwable) {
                    onResult(null) // Handle the network error
                }
            })
        }
    }

