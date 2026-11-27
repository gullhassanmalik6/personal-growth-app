package com.ghm.personalgrowth.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.utils.WellnessRoomStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WellnessViewModel(
    application: Application,
    private val database: FitnessDatabase
) : AndroidViewModel(application) {

    private val _todaySleepMinutes = MutableLiveData<Int>(-1)
    val todaySleepMinutes: LiveData<Int> = _todaySleepMinutes

    private val _habits = MutableLiveData<List<WellnessRoomStore.HabitLine>>(emptyList())
    val habits: LiveData<List<WellnessRoomStore.HabitLine>> = _habits

    fun refreshSleep() {
        viewModelScope.launch {
            val minutes = withContext(Dispatchers.IO) {
                val dao = database.fitnessDao()
                WellnessRoomStore.ensureMigrated(getApplication(), dao)
                WellnessRoomStore.getTodaySleepMinutes(dao)
            }
            _todaySleepMinutes.value = minutes
        }
    }

    fun saveSleep(minutes: Int, bed: String?, wake: String?) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val dao = database.fitnessDao()
                WellnessRoomStore.ensureMigrated(getApplication(), dao)
                WellnessRoomStore.saveTodaySleepMinutes(dao, minutes, bed, wake)
            }
            _todaySleepMinutes.value = minutes
        }
    }

    fun refreshHabits() {
        viewModelScope.launch {
            val lines = withContext(Dispatchers.IO) {
                val dao = database.fitnessDao()
                WellnessRoomStore.ensureMigrated(getApplication(), dao)
                WellnessRoomStore.loadHabits(dao)
            }
            _habits.value = lines
        }
    }

    fun saveHabits(lines: List<WellnessRoomStore.HabitLine>) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val dao = database.fitnessDao()
                WellnessRoomStore.ensureMigrated(getApplication(), dao)
                WellnessRoomStore.saveHabitLines(dao, lines)
            }
            _habits.value = lines
        }
    }
}

class WellnessViewModelFactory(
    private val application: Application,
    private val database: FitnessDatabase
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WellnessViewModel::class.java)) {
            return WellnessViewModel(application, database) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
