package com.ghm.personalgrowth.api

import retrofit2.Call
import retrofit2.http.GET
import com.ghm.personalgrowth.model.Quote

interface ZenQuotesApi {
    @GET("quotes")
    fun getQuotes(): Call<List<Quote>>
}
