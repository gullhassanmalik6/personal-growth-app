package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.Database.FitnessDatabase

class WaterIntakeViewModelFactory(
    private val database: FitnessDatabase
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WaterIntakeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WaterIntakeViewModel(database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
