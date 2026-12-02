package com.ghm.personalgrowth.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.WaterIntake
import com.ghm.personalgrowth.Database.WaterIntakeDao
import com.ghm.personalgrowth.Database.WaterIntakeSettings
import com.ghm.personalgrowth.challenges.ChallengeProgressRules
import com.ghm.personalgrowth.challenges.ChallengeRepository
import com.ghm.personalgrowth.utils.WaterReminderRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WaterIntakeViewModel(private val database: FitnessDatabase) : ViewModel() {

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
                syncChallengeWater(dateString)
            }
            loadTodayData()
        }
    }

    /** Keeps hydration challenges in step with today's water total (never blocks water logging). */
    private suspend fun syncChallengeWater(waterDateString: String) {
        try {
            val total = database.waterIntakeDao().getTotalWaterByDate(waterDateString) ?: 0.0
            ChallengeRepository.from(database)
                .syncWaterProgress(ChallengeProgressRules.todayString(), total)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("WaterIntakeViewModel", "Challenge water sync failed", e)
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
            val goalValue = _goal.value ?: 1.0
            _progressPercentage.value = WaterReminderRules.progressPercent(total, goalValue)
        }
    }

    fun loadSettings() {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                database.waterIntakeSettingsDao().getSettings()
            } ?: getDefaultSettings()
            _settings.value = settings
            _goal.value = settings.dailyGoal
            if (withContext(Dispatchers.IO) { database.waterIntakeSettingsDao().getSettings() } == null) {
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
                syncChallengeWater(dateFormat.format(Date()))
            }
            loadTodayData()
        }
    }

    fun deleteTodayRecords(date: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.waterIntakeDao().deleteWaterIntakeByDate(date)
                syncChallengeWater(dateFormat.format(Date()))
            }
            loadTodayData()
            loadHistory()
        }
    }

    fun getNextReminderTime(): String {
        val settings = _settings.value ?: return ""
        val now = System.currentTimeMillis()
        val at = WaterReminderRules.nextReminderAtMillis(
            enabled = settings.enabled,
            nowMillis = now,
            windowStartMillis = parseTime(settings.startTime),
            windowEndMillis = parseTime(settings.endTime),
            intervalMinutes = settings.intervalMinutes
        ) ?: return ""
        return formatTime(at)
    }

    private fun parseTime(timeString: String): Long {
        val parts = timeString.split(":")
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 8)
        calendar.set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 0)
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
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, amPm)
    }

    private fun getDefaultSettings(): WaterIntakeSettings {
        return WaterIntakeSettings(
            dailyGoal = 2500.0,
            startTime = "08:00",
            endTime = "22:00",
            intervalMinutes = 120,
            enabled = true
        )
    }
}
