package com.ghm.personalgrowth.Fragment

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.HabitAdapter
import com.ghm.personalgrowth.Database.*
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.TabWellnessBinding
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class WellnessTabFragment : Fragment() {
    
    private var _binding: TabWellnessBinding? = null
    private val binding get() = _binding!!
    private lateinit var fitnessDatabase: FitnessDatabase
    private lateinit var habitAdapter: HabitAdapter
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabWellnessBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        fitnessDatabase = (requireActivity().application as MyApp).fitnessDatabase
        
        setupHabitRecyclerView()
        setupClickListeners()
        loadData()
    }
    
    private fun setupHabitRecyclerView() {
        habitAdapter = HabitAdapter(
            habits = emptyList(),
            onHabitChecked = { habit, isChecked ->
                handleHabitCompletion(habit, isChecked)
            },
            onHabitDelete = { habit ->
                confirmDeleteHabit(habit)
            }
        )
        
        binding.rvHabits.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = habitAdapter
        }
    }
    
    private fun handleHabitCompletion(habit: Habit, isChecked: Boolean) {
        lifecycleScope.launch {
            val today = dateFormat.format(Date())
            
            if (isChecked) {
                // Mark as completed
                val updatedHabit = habit.copy(
                    lastCompletedDate = Date(),
                    currentStreak = habit.currentStreak + 1,
                    bestStreak = maxOf(habit.bestStreak, habit.currentStreak + 1)
                )
                fitnessDatabase.fitnessDao().updateHabit(updatedHabit)
                
                // Log completion
                val habitLog = HabitLog(
                    habitId = habit.id,
                    dateString = today,
                    isCompleted = true,
                    note = null,
                    timestamp = Date()
                )
                fitnessDatabase.fitnessDao().insertHabitLog(habitLog)
                
                Toast.makeText(requireContext(), "🔥 Streak: ${updatedHabit.currentStreak} days!", Toast.LENGTH_SHORT).show()
            } else {
                // Uncheck - reset streak
                val updatedHabit = habit.copy(
                    lastCompletedDate = null,
                    currentStreak = 0
                )
                fitnessDatabase.fitnessDao().updateHabit(updatedHabit)
                
                Toast.makeText(requireContext(), "Habit unchecked", Toast.LENGTH_SHORT).show()
            }
            
            loadData() // Refresh display
        }
    }
    
    private fun confirmDeleteHabit(habit: Habit) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Habit")
            .setMessage("Are you sure you want to delete \"${habit.name}\"? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                deleteHabit(habit)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun deleteHabit(habit: Habit) {
        lifecycleScope.launch {
            fitnessDatabase.fitnessDao().deleteHabit(habit)
            Toast.makeText(requireContext(), "Habit deleted", Toast.LENGTH_SHORT).show()
            loadData()
        }
    }
    
    private fun setupClickListeners() {
        // Sleep logging
        binding.btnLogSleep.setOnClickListener {
            showSleepDialog()
        }
        
        // Mood buttons
        binding.btnMoodAwesome.setOnClickListener { logMood("Awesome") }
        binding.btnMoodGood.setOnClickListener { logMood("Good") }
        binding.btnMoodOkay.setOnClickListener { logMood("Okay") }
        binding.btnMoodBad.setOnClickListener { logMood("Sad") }
        
        // Habit management
        binding.btnAddHabit.setOnClickListener {
            showAddHabitDialog()
        }
    }
    
    private fun loadData() {
        lifecycleScope.launch {
            // Load last night's sleep
            val yesterday = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            val dateString = dateFormat.format(yesterday.time)
            
            val sleepRecord = fitnessDatabase.fitnessDao().getSleepByDate(dateString)
            if (sleepRecord != null) {
                val hours = sleepRecord.sleepHours.toInt()
                val minutes = ((sleepRecord.sleepHours - hours) * 60).toInt()
                binding.tvLastNightSleep.text = "${hours}h ${minutes}m"
            }
            
            // Load today's mood
            val todayStr = dateFormat.format(Date())
            val moodRecords = fitnessDatabase.fitnessDao().getMoodByDate(todayStr)
            if (moodRecords.isNotEmpty()) {
                binding.tvTodayMood.text = "Today: ${moodRecords.first().mood} 😊"
            }
            
            // Load habits
            val habits = fitnessDatabase.fitnessDao().getAllHabits()
            if (habits.isEmpty()) {
                binding.tvNoHabits.visibility = View.VISIBLE
                binding.rvHabits.visibility = View.GONE
            } else {
                binding.tvNoHabits.visibility = View.GONE
                binding.rvHabits.visibility = View.VISIBLE
                habitAdapter.updateHabits(habits)
            }
        }
    }
    
    private fun showSleepDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(
            android.R.layout.select_dialog_item, null
        )
        
        val linearLayout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 40, 60, 40)
        }
        
        // Bedtime
        val bedtimeLabel = TextView(requireContext()).apply {
            text = "Bedtime"
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#333333"))
        }
        linearLayout.addView(bedtimeLabel)
        
        val bedtimeButton = androidx.appcompat.widget.AppCompatButton(requireContext()).apply {
            text = "Select Time"
            setBackgroundResource(R.drawable.custom_edittext_background)
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16, 0, 32) }
        }
        linearLayout.addView(bedtimeButton)
        
        var selectedBedtime: Date? = null
        bedtimeButton.setOnClickListener {
            showTimePicker { hours, minutes ->
                val calendar = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hours)
                    set(Calendar.MINUTE, minutes)
                    set(Calendar.SECOND, 0)
                }
                selectedBedtime = calendar.time
                val amPm = if (hours >= 12) "PM" else "AM"
                val hour12 = if (hours > 12) hours - 12 else if (hours == 0) 12 else hours
                bedtimeButton.text = String.format("%02d:%02d %s", hour12, minutes, amPm)
            }
        }
        
        // Wake time
        val wakeTimeLabel = TextView(requireContext()).apply {
            text = "Wake Up Time"
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#333333"))
        }
        linearLayout.addView(wakeTimeLabel)
        
        val wakeTimeButton = androidx.appcompat.widget.AppCompatButton(requireContext()).apply {
            text = "Select Time"
            setBackgroundResource(R.drawable.custom_edittext_background)
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16, 0, 32) }
        }
        linearLayout.addView(wakeTimeButton)
        
        var selectedWakeTime: Date? = null
        wakeTimeButton.setOnClickListener {
            showTimePicker { hours, minutes ->
                val calendar = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hours)
                    set(Calendar.MINUTE, minutes)
                    set(Calendar.SECOND, 0)
                }
                selectedWakeTime = calendar.time
                val amPm = if (hours >= 12) "PM" else "AM"
                val hour12 = if (hours > 12) hours - 12 else if (hours == 0) 12 else hours
                wakeTimeButton.text = String.format("%02d:%02d %s", hour12, minutes, amPm)
            }
        }
        
        // Sleep Quality Slider
        val qualityLabel = TextView(requireContext()).apply {
            text = "Sleep Quality (1-10)"
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#333333"))
        }
        linearLayout.addView(qualityLabel)
        
        val qualityValue = TextView(requireContext()).apply {
            text = "7"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.parseColor("#0077FF"))
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 16, 0, 8) }
        }
        linearLayout.addView(qualityValue)
        
        val qualitySlider = android.widget.SeekBar(requireContext()).apply {
            max = 10
            min = 1
            progress = 7
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 8, 0, 16) }
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    qualityValue.text = progress.toString()
                }
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
            })
        }
        linearLayout.addView(qualitySlider)
        
        AlertDialog.Builder(requireContext())
            .setTitle("Log Sleep")
            .setView(linearLayout)
            .setPositiveButton("Save") { _, _ ->
                if (selectedBedtime != null && selectedWakeTime != null) {
                    val quality = qualitySlider.progress
                    saveSleepRecordEnhanced(selectedBedtime!!, selectedWakeTime!!, quality)
                } else {
                    Toast.makeText(requireContext(), "Please select both bedtime and wake time", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showTimePicker(onTimeSelected: (Int, Int) -> Unit) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                onTimeSelected(hourOfDay, minute)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }
    
    private fun saveSleepRecordEnhanced(bedtime: Date, wakeTime: Date, quality: Int) {
        lifecycleScope.launch {
            val yesterday = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            
            // Calculate sleep duration
            var durationMillis = wakeTime.time - bedtime.time
            if (durationMillis < 0) {
                durationMillis += 24 * 60 * 60 * 1000 // Add 24 hours if wake time is next day
            }
            val sleepHours = durationMillis / (1000.0 * 60 * 60)
            
            // Format times as HH:mm
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            
            val record = SleepRecord(
                dateString = dateFormat.format(yesterday.time),
                sleepHours = sleepHours,
                sleepQuality = quality,
                bedTime = timeFormat.format(bedtime),
                wakeTime = timeFormat.format(wakeTime),
                timestamp = Date()
            )
            
            fitnessDatabase.fitnessDao().insertSleepRecord(record)
            
            // Calculate efficiency (quality / 10 * 100)
            val efficiency = (quality / 10.0 * 100).toInt()
            
            Toast.makeText(
                requireContext(),
                "Sleep logged! 😴\n${String.format("%.1f", sleepHours)} hours | Quality: $quality/10 | Efficiency: $efficiency%",
                Toast.LENGTH_LONG
            ).show()
            loadData()
        }
    }
    
    private fun saveSleepRecord(hours: Double) {
        lifecycleScope.launch {
            val yesterday = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            
            val record = SleepRecord(
                dateString = dateFormat.format(yesterday.time),
                sleepHours = hours,
                sleepQuality = 7, // Default quality
                bedTime = null,
                wakeTime = null,
                timestamp = Date()
            )
            
            fitnessDatabase.fitnessDao().insertSleepRecord(record)
            
            Toast.makeText(requireContext(), "Sleep logged! 😴", Toast.LENGTH_SHORT).show()
            loadData()
        }
    }
    
    private fun logMood(mood: String) {
        lifecycleScope.launch {
            val record = MoodRecord(
                dateString = dateFormat.format(Date()),
                mood = mood,
                note = null,
                timestamp = Date()
            )
            
            fitnessDatabase.fitnessDao().insertMoodRecord(record)
            
            binding.tvTodayMood.text = "Today: $mood 😊"
            Toast.makeText(requireContext(), "Mood logged!", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showAddHabitDialog() {
        val input = EditText(requireContext()).apply {
            hint = "Habit name (e.g., Morning Meditation)"
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Create Habit")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val habitName = input.text.toString()
                if (habitName.isNotBlank()) {
                    createHabit(habitName)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun createHabit(name: String) {
        lifecycleScope.launch {
            val habit = Habit(
                name = name,
                icon = "✨",
                targetFrequency = 7, // Daily
                currentStreak = 0,
                bestStreak = 0,
                lastCompletedDate = null
            )
            
            fitnessDatabase.fitnessDao().insertHabit(habit)
            
            Toast.makeText(requireContext(), "Habit created! 🎯", Toast.LENGTH_SHORT).show()
            loadData()
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

