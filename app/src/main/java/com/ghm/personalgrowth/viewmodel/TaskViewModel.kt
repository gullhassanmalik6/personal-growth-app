package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.Database.TaskDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskViewModel(private val database: TaskDatabase) : ViewModel() {
    
    private val _tasks = MutableLiveData<List<Task>>()
    val tasks: LiveData<List<Task>> = _tasks
    
    private val _completedTasks = MutableLiveData<List<Task>>()
    val completedTasks: LiveData<List<Task>> = _completedTasks
    
    private val _pendingTasks = MutableLiveData<List<Task>>()
    val pendingTasks: LiveData<List<Task>> = _pendingTasks
    
    private val _taskStats = MutableLiveData<TaskStats>()
    val taskStats: LiveData<TaskStats> = _taskStats
    
    data class TaskStats(
        val totalTasks: Int,
        val completedTasks: Int,
        val pendingTasks: Int,
        val completionPercentage: Int
    )
    
    fun loadAllTasks() {
        viewModelScope.launch {
            val allTasks = withContext(Dispatchers.IO) {
                database.taskDao().getAllTasks()
            }
            _tasks.value = allTasks
            updateTaskStats(allTasks)
        }
    }
    
    fun loadPendingTasks() {
        viewModelScope.launch {
            val pendingTasks = withContext(Dispatchers.IO) {
                database.taskDao().getAllTasks().filter { !it.isCompleted }
            }
            _pendingTasks.value = pendingTasks
        }
    }
    
    fun loadCompletedTasks() {
        viewModelScope.launch {
            val completedTasks = withContext(Dispatchers.IO) {
                database.taskDao().getAllTasks().filter { it.isCompleted }
            }
            _completedTasks.value = completedTasks
        }
    }
    
    fun insertTask(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.taskDao().insertTask(task)
            }
            loadAllTasks()
        }
    }
    
    fun updateTask(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.taskDao().updateTask(task)
            }
            loadAllTasks()
        }
    }
    
    fun deleteTask(task: Task) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.taskDao().deleteTask(task)
            }
            loadAllTasks()
        }
    }
    
    fun toggleTaskCompletion(task: Task) {
        val updatedTask = task.copy(isCompleted = !task.isCompleted)
        updateTask(updatedTask)
    }
    
    private fun updateTaskStats(allTasks: List<Task>) {
        val totalTasks = allTasks.size
        val completedTasks = allTasks.count { it.isCompleted }
        val pendingTasks = totalTasks - completedTasks
        val completionPercentage = if (totalTasks > 0) {
            (completedTasks.toFloat() / totalTasks * 100).toInt()
        } else {
            0
        }
        
        _taskStats.value = TaskStats(
            totalTasks = totalTasks,
            completedTasks = completedTasks,
            pendingTasks = pendingTasks,
            completionPercentage = completionPercentage
        )
    }
}
