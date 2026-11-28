package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

class TaskViewModel(private val database: FitnessDatabase) : ViewModel() {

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
            val pending = withContext(Dispatchers.IO) {
                database.taskDao().getAllTasks().filter { !it.isCompleted }
            }
            _pendingTasks.value = pending
        }
    }

    fun loadCompletedTasks() {
        viewModelScope.launch {
            val completed = withContext(Dispatchers.IO) {
                database.taskDao().getAllTasks().filter { it.isCompleted }
            }
            _completedTasks.value = completed
        }
    }

    suspend fun getTaskById(taskId: Int): Task? {
        return withContext(Dispatchers.IO) {
            database.taskDao().getTaskById(taskId)
        }
    }

    suspend fun upsertTask(task: Task): Task {
        return withContext(Dispatchers.IO) {
            if (task.id > 0) {
                database.taskDao().updateTask(task)
                task
            } else {
                val id = database.taskDao().insertTask(task).toInt()
                task.copy(id = id)
            }
        }
    }

    suspend fun deleteTaskById(taskId: Int) {
        withContext(Dispatchers.IO) {
            database.taskDao().deleteTaskById(taskId)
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
        updateTask(task.copy(isCompleted = !task.isCompleted))
    }

    fun scheduleOnTimetable(task: Task, day: Date, start: Date, end: Date) {
        updateTask(
            task.copy(
                selectedDate = day,
                startTime = start,
                endTime = end,
                onTimetable = true,
                reminderTime = if (task.alertEnabled) start else task.reminderTime
            )
        )
    }

    fun unscheduleFromTimetable(task: Task) {
        updateTask(task.copy(onTimetable = false))
    }

    private fun updateTaskStats(allTasks: List<Task>) {
        val totalTasks = allTasks.size
        val completedCount = allTasks.count { it.isCompleted }
        val pendingCount = totalTasks - completedCount
        val completionPercentage = if (totalTasks > 0) {
            (completedCount.toFloat() / totalTasks * 100).toInt()
        } else {
            0
        }
        _taskStats.value = TaskStats(
            totalTasks = totalTasks,
            completedTasks = completedCount,
            pendingTasks = pendingCount,
            completionPercentage = completionPercentage
        )
    }
}
