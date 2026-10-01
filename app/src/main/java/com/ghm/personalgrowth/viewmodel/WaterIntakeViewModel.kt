package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.WaterIntake
import com.ghm.personalgrowth.Database.WaterIntakeDao
import com.ghm.personalgrowth.Database.WaterIntakeDatabase
import com.ghm.personalgrowth.Database.WaterIntakeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class WaterIntakeViewModel(private val database: WaterIntakeDatabase) : ViewModel() {
    
    private val _todayWaterIntake = MutableLiveData<List<WaterIntake>>()
    val todayWaterIntake: LiveData<List<WaterIntake>> = _todayWaterIntake
    
    private val _todayTotal = MutableLiveData<Double>()
    val todayTotal: LiveData<Double> = _todayTotal
    
    private val _goal = MutableLiveData<Double>()
    val goal: LiveData<Double> = _goal
    
    private val _settings = MutableLiveData<WaterIntakeSettings>()
    val settings: LiveData<WaterIntakeSettings> = _settings
    
    private val _history = MutableLiveData<List<WaterIntakeDao.WaterIntakeHistory>>()
    val history: LiveData<List<WaterIntakeDao.WaterIntakeHistory>> = _history
    
    private val _progressPercentage = MutableLiveData<Int>()
    val progressPercentage: LiveData<Int> = _progressPercentage
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
    init {
        loadSettings()
        loadTodayData()
    }
    
    fun addWaterIntake(amount: Double) {
        viewModelScope.launch {
            val currentDate = Date()
            val dateString = dateFormat.format(currentDate)
            
            val waterIntake = WaterIntake(
                amount = amount,
                timestamp = currentDate,
                dateString = dateString
            )
            
            withContext(Dispatchers.IO) {
                database.waterIntakeDao().insertWaterIntake(waterIntake)
            }
            
            loadTodayData()
        }
    }
    
    fun loadTodayData() {
        viewModelScope.launch {
            val dateString = dateFormat.format(Date())
            
            val intakeList = withContext(Dispatchers.IO) {
                database.waterIntakeDao().getWaterIntakeByDate(dateString)
            }
            
            val total = withContext(Dispatchers.IO) {
                database.waterIntakeDao().getTotalWaterByDate(dateString) ?: 0.0
            }
            
            _todayWaterIntake.value = intakeList
            _todayTotal.value = total
            
            // Update progress percentage
            val goalValue = _goal.value ?: 1.0
            val progress = if (goalValue > 0) {
                ((total / goalValue) * 100).toInt().coerceIn(0, 100)
            } else {
                0
            }
            _progressPercentage.value = progress
        }
    }
    
    fun loadSettings() {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                database.waterIntakeSettingsDao().getSettings()
            } ?: getDefaultSettings()
            
            _settings.value = settings
            _goal.value = settings.dailyGoal
            
            // Ensure settings exist in database
            if (settings == getDefaultSettings()) {
                updateSettings(settings)
            }
        }
    }
    
    fun updateSettings(settings: WaterIntakeSettings) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.waterIntakeSettingsDao().insertOrUpdateSettings(settings)
            }
            _settings.value = settings
            _goal.value = settings.dailyGoal
        }
    }
    
    fun loadHistory(days: Int = 7) {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -days)
            val startDate = dateFormat.format(calendar.time)
            
            val history = withContext(Dispatchers.IO) {
                database.waterIntakeDao().getWaterIntakeHistory(startDate, days)
            }
            
            _history.value = history
        }
    }
    
    fun deleteWaterIntake(id: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.waterIntakeDao().deleteWaterIntake(id)
            }
            loadTodayData()
        }
    }
    
    fun deleteTodayRecords(date: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.waterIntakeDao().deleteWaterIntakeByDate(date)
            }
            loadTodayData()
            loadHistory()
        }
    }
    
    fun getNextReminderTime(): String {
        val settings = _settings.value ?: return ""
        if (!settings.enabled) return ""
        
        val calendar = Calendar.getInstance()
        val currentTime = calendar.timeInMillis
        
        val startTime = parseTime(settings.startTime)
        val endTime = parseTime(settings.endTime)
        
        // Check if current time is within reminder window
        if (currentTime >= startTime && currentTime <= endTime) {
            val nextReminder = currentTime + (settings.intervalMinutes * 60 * 1000L)
            return formatTime(nextReminder)
        }
        
        // If before start time, return start time
        if (currentTime < startTime) {
            return formatTime(startTime)
        }
        
        // If after end time, return tomorrow's start time
        return formatTime(startTime + (24 * 60 * 60 * 1000L))
    }
    
    private fun parseTime(timeString: String): Long {
        val parts = timeString.split(":")
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, parts[0].toInt())
        calendar.set(Calendar.MINUTE, parts[1].toInt())
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
    
    private fun formatTime(timeMillis: Long): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timeMillis
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val amPm = if (hour >= 12) "PM" else "AM"
        val hour12 = if (hour > 12) hour - 12 else if (hour == 0) 12 else hour
        return String.format("%d:%02d %s", hour12, minute, amPm)
    }
    
    private fun getDefaultSettings(): WaterIntakeSettings {
        return WaterIntakeSettings(
            dailyGoal = 2500.0, // 2.5L default
            startTime = "08:00",
            endTime = "22:00",
            intervalMinutes = 120, // 2 hours
            enabled = true
        )
    }
    
    fun getMotivationalMessage(): String {
        val progress = _progressPercentage.value ?: 0
        return when {
            progress >= 100 -> "Goal achieved! 🎉"
            progress >= 75 -> "Almost there! Keep going 💪"
            progress >= 50 -> "Halfway there 💧"
            progress >= 25 -> "Nice! Keep it up 🌊"
            else -> "Let's start hydrating! 💧"
        }
    }
}

