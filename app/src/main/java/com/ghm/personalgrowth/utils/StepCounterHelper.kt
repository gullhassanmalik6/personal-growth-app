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
    private var todaySteps = 0
    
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
                
                // Calculate steps since app started
                val stepsSinceStart = totalSteps - (initialStepCount ?: 0)
                todaySteps += stepsSinceStart
                initialStepCount = totalSteps
                
                // Update LiveData
                _stepCount.postValue(todaySteps)
                
                // Calculate calories (approximate: 0.04 calories per step)
                val calories = todaySteps * 0.04
                _caloriesBurned.postValue(calories)
                
                // Calculate distance (approximate: 0.762 meters per step)
                val distanceKm = (todaySteps * 0.762) / 1000
                _distance.postValue(distanceKm)
                
                // Save to database
                saveSteps()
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
            if (record != null) {
                todaySteps = record.steps
                _stepCount.postValue(todaySteps)
                _caloriesBurned.postValue(record.calories ?: 0.0)
                _distance.postValue(record.distance ?: 0.0)
            }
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

