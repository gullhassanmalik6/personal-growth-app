package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.api.RetrofitInstance
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.model.CardItem
import com.ghm.personalgrowth.model.PexelsResponse
import com.ghm.personalgrowth.model.Quote
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class QuoteViewModel : ViewModel() {
    
    private val _quotes = MutableLiveData<List<CardItem>>()
    val quotes: LiveData<List<CardItem>> = _quotes
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error
    
    fun fetchQuotations() {
        _isLoading.value = true
        _error.value = null
        
        viewModelScope.launch {
            RetrofitInstance.zenQuotesApi.getQuotes().enqueue(object : Callback<List<Quote>> {
                override fun onResponse(call: Call<List<Quote>>, response: Response<List<Quote>>) {
                    _isLoading.value = false
                    
                    if (response.isSuccessful && response.body() != null) {
                        val quotes = response.body()!!
                        val items = mutableListOf<CardItem>()
                        var completedRequests = 0
                        
                        for (quote in quotes) {
                            fetchPexelsImage(quote.a) { imageUrl ->
                                items.add(CardItem(title = quote.a, description = quote.q, imageUrl = imageUrl))
                                completedRequests++
                                
                                if (completedRequests == quotes.size) {
                                    _quotes.value = items
                                }
                            }
                        }
                    } else {
                        _error.value = "Failed to load quotes"
                    }
                }
                
                override fun onFailure(call: Call<List<Quote>>, t: Throwable) {
                    _isLoading.value = false
                    _error.value = "Error: ${t.message}"
                }
            })
        }
    }
    
    private fun fetchPexelsImage(query: String, callback: (String?) -> Unit) {
        if (!ApiConfig.hasPexelsKey()) {
            callback(null)
            return
        }
        RetrofitInstance.pexelsApi.searchImages(ApiConfig.PEXELS_API_KEY, query)
            .enqueue(object : Callback<PexelsResponse> {
                override fun onResponse(call: Call<PexelsResponse>, response: Response<PexelsResponse>) {
                    if (response.isSuccessful && response.body() != null) {
                        val imageUrl = response.body()!!.photos.firstOrNull()?.src?.large
                        callback(imageUrl)
                    } else {
                        callback(null)
                    }
                }
                
                override fun onFailure(call: Call<PexelsResponse>, t: Throwable) {
                    callback(null)
                }
            })
    }
}
