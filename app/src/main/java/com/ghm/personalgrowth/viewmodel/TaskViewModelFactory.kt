package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.Database.TaskDatabase

class TaskViewModelFactory(private val database: TaskDatabase) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            return TaskViewModel(database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
