package com.ghm.personalgrowth.utils

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.StepsRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class StepCounterHelper(
    private val context: Context,
    private val database: FitnessDatabase
) : SensorEventListener {
    
    private val sensorManager: SensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    
    private val _stepCount = MutableLiveData<Int>(0)
    val stepCount: LiveData<Int> = _stepCount
    
    private val _caloriesBurned = MutableLiveData<Double>(0.0)
    val caloriesBurned: LiveData<Double> = _caloriesBurned
    
    private val _distance = MutableLiveData<Double>(0.0) // in km
    val distance: LiveData<Double> = _distance
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private var initialStepCount: Int? = null
    @Volatile private var todaySteps = 0
    // Sensor events can arrive before the async DB load finishes; buffer them
    // so the load cannot overwrite/double-count today's steps.
    @Volatile private var loaded = false
    @Volatile private var pendingSteps = 0
    @Volatile private var currentDate: String = dateFormat.format(Date())
    private var lastSaveAt = 0L
    
    init {
        loadTodaySteps()
    }
    
    /**
     * Check if step counter is available on this device
     */
    fun isStepCounterAvailable(): Boolean {
        return stepSensor != null
    }
    
    /**
     * Start listening to step counter
     */
    fun startCounting() {
        if (stepSensor != null) {
            sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI)
        }
    }
    
    /**
     * Stop listening to step counter
     */
    fun stopCounting() {
        sensorManager.unregisterListener(this)
    }
    
    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                val totalSteps = it.values[0].toInt()
                
                // Initialize if first reading
                if (initialStepCount == null) {
                    initialStepCount = totalSteps
                }
                
                // Date rollover while the app stays open: start a fresh day.
                val today = dateFormat.format(Date())
                if (today != currentDate) {
                    currentDate = today
                    todaySteps = 0
                    pendingSteps = 0
                    loaded = true
                }
                // Calculate steps since last sensor event
                val stepsSinceStart = (totalSteps - (initialStepCount ?: totalSteps))
                    .coerceAtLeast(0)
                if (loaded) todaySteps += stepsSinceStart else pendingSteps += stepsSinceStart
                initialStepCount = totalSteps
                
                // Update LiveData
                _stepCount.postValue(todaySteps + pendingSteps)
                
                // Calculate calories (approximate: 0.04 calories per step)
                val calories = (todaySteps + pendingSteps) * 0.04
                _caloriesBurned.postValue(calories)
                
                // Calculate distance (approximate: 0.762 meters per step)
                val distanceKm = ((todaySteps + pendingSteps) * 0.762) / 1000
                _distance.postValue(distanceKm)
                
                // Save to database (throttled; sensor fires frequently)
                val now = System.currentTimeMillis()
                if (loaded && now - lastSaveAt >= 5_000L) {
                    lastSaveAt = now
                    saveSteps()
                }
            }
        }
    }
    
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed for step counter
    }
    
    private fun loadTodaySteps() {
        CoroutineScope(Dispatchers.IO).launch {
            val dateString = dateFormat.format(Date())
            val record = database.fitnessDao().getStepsByDate(dateString)
            todaySteps = (record?.steps ?: 0) + pendingSteps
            pendingSteps = 0
            loaded = true
            _stepCount.postValue(todaySteps)
            _caloriesBurned.postValue(todaySteps * 0.04)
            _distance.postValue((todaySteps * 0.762) / 1000)
        }
    }
    
    private fun saveSteps() {
        CoroutineScope(Dispatchers.IO).launch {
            val dateString = dateFormat.format(Date())
            val record = StepsRecord(
                dateString = dateString,
                steps = todaySteps,
                calories = _caloriesBurned.value,
                distance = _distance.value,
                activeMinutes = null // Can be calculated if needed
            )
            database.fitnessDao().insertStepsRecord(record)
        }
    }
    
    /**
     * Reset step counter for testing purposes
     */
    fun resetSteps() {
        todaySteps = 0
        initialStepCount = null
        _stepCount.postValue(0)
        _caloriesBurned.postValue(0.0)
        _distance.postValue(0.0)
    }
}

