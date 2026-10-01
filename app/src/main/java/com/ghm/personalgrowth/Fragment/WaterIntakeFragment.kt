package com.ghm.personalgrowth.Fragment

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.WaterIntakeDao
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentWaterReminderBinding
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModel
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModelFactory
import java.text.SimpleDateFormat
import java.util.*

class WaterIntakeFragment : Fragment() {
    
    private var _binding: FragmentWaterReminderBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: WaterIntakeViewModel
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWaterReminderBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize ViewModel
        val database = (requireActivity().application as MyApp).waterIntakeDatabase
        val factory = WaterIntakeViewModelFactory(database)
        viewModel = ViewModelProvider(this, factory)[WaterIntakeViewModel::class.java]
        
        setupClickListeners()
        observeViewModel()
        
        // Initial load
        viewModel.loadTodayData()
        viewModel.loadHistory()
    }
    
    private fun setupClickListeners() {
        // Quick add buttons (these are your "add water" buttons)
        binding.btnAdd200.setOnClickListener { addWaterIntake(200.0) }
        binding.btnAdd500.setOnClickListener { addWaterIntake(500.0) }
        binding.btnAdd1L.setOnClickListener { addWaterIntake(1000.0) }
        
        // View history button
        binding.btnViewHistory.setOnClickListener { showHistoryDialog() }
        
        // Reset today button
        binding.btnResetToday.setOnClickListener { showResetConfirmationDialog() }
        
        // Goal setting
        binding.goalSection.setOnClickListener { showGoalSettingDialog() }
        
        // Enable Reminders Toggle
        binding.toggleEnableReminders.setOnCheckedChangeListener { _, isChecked ->
            viewModel.settings.value?.let { settings ->
                val updatedSettings = settings.copy(enabled = isChecked)
                viewModel.updateSettings(updatedSettings)
            }
        }
        
        // Start Time
        binding.tvStartTime.setOnClickListener { showStartTimePicker() }
        
        // End Time
        binding.tvEndTime.setOnClickListener { showEndTimePicker() }
        
        // Interval
        binding.tvInterval.setOnClickListener { showIntervalDialog() }
    }
    
    private fun observeViewModel() {
        // Observe today's water intake
        viewModel.todayTotal.observe(viewLifecycleOwner) { total ->
            updateProgress(total)
            binding.tvConsumedAmount.text = formatAmount(total)
        }
        
        // Observe goal
        viewModel.goal.observe(viewLifecycleOwner) { goal ->
            binding.tvDailyGoalDisplay.text = formatAmount(goal)
            binding.tvGoalText.text = "/ ${formatAmount(goal)}"
            updateProgress(viewModel.todayTotal.value ?: 0.0)
        }
        
        // Observe progress percentage
        viewModel.progressPercentage.observe(viewLifecycleOwner) { progress ->
            binding.waterProgress.progress = progress
        }
        
        // Observe settings
        viewModel.settings.observe(viewLifecycleOwner) { settings ->
            binding.tvStartTime.text = formatTimeDisplay(settings.startTime)
            binding.tvEndTime.text = formatTimeDisplay(settings.endTime)
            binding.toggleEnableReminders.isChecked = settings.enabled
            binding.tvInterval.text = "Every ${settings.intervalMinutes / 60} hours"
        }
    }
    
    private fun addWaterIntake(amount: Double) {
        viewModel.addWaterIntake(amount)
        Toast.makeText(
            requireContext(),
            "Added ${formatAmount(amount)}",
            Toast.LENGTH_SHORT
        ).show()
    }
    
    private fun showGoalSettingDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_custom_water_amount, null)
        val seekBar = dialogView.findViewById<SeekBar>(R.id.seekBarAmount)
        val tvAmount = dialogView.findViewById<android.widget.TextView>(R.id.tvAmount)
        
        val currentGoal = viewModel.goal.value ?: 2500.0
        val progress = ((currentGoal / 100) - 1).toInt().coerceIn(0, 49)
        var selectedAmount = currentGoal
        
        seekBar.max = 49 // 0-5000ml in 100ml increments (1-50 units, representing 1L to 5L)
        seekBar.progress = progress
        tvAmount.text = formatAmount(selectedAmount)
        
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                selectedAmount = (progress + 1) * 100.0 // 1-5L range
                tvAmount.text = "Daily Goal: ${formatAmount(selectedAmount)}"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        
        AlertDialog.Builder(requireContext())
            .setTitle("Set Daily Goal")
            .setView(dialogView)
            .setPositiveButton("Set") { _, _ ->
                viewModel.settings.value?.let { settings ->
                    val updatedSettings = settings.copy(dailyGoal = selectedAmount)
                    viewModel.updateSettings(updatedSettings)
                    Toast.makeText(requireContext(), "Daily goal updated", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showStartTimePicker() {
        val settings = viewModel.settings.value ?: return
        val time = parseTimeString(settings.startTime)
        
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                val newTime = String.format("%02d:%02d", hourOfDay, minute)
                settings.copy(startTime = newTime).let {
                    viewModel.updateSettings(it)
                }
            },
            time.first,
            time.second,
            false
        ).show()
    }
    
    private fun showEndTimePicker() {
        val settings = viewModel.settings.value ?: return
        val time = parseTimeString(settings.endTime)
        
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                val newTime = String.format("%02d:%02d", hourOfDay, minute)
                settings.copy(endTime = newTime).let {
                    viewModel.updateSettings(it)
                }
            },
            time.first,
            time.second,
            false
        ).show()
    }
    
    private fun showIntervalDialog() {
        val intervals = arrayOf("1 hour", "2 hours", "3 hours", "4 hours")
        val currentInterval = viewModel.settings.value?.intervalMinutes ?: 120
        val selectedIndex = when (currentInterval) {
            60 -> 0
            120 -> 1
            180 -> 2
            240 -> 3
            else -> 1
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Select Interval")
            .setSingleChoiceItems(intervals, selectedIndex) { _, which ->
                val minutes = when (which) {
                    0 -> 60
                    1 -> 120
                    2 -> 180
                    3 -> 240
                    else -> 120
                }
                viewModel.settings.value?.let { settings ->
                    val updatedSettings = settings.copy(intervalMinutes = minutes)
                    viewModel.updateSettings(updatedSettings)
                }
            }
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
    
    private fun showResetConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Reset Today")
            .setMessage("Are you sure you want to reset today's water intake? This action cannot be undone.")
            .setPositiveButton("Reset") { _, _ ->
                resetTodayStatistics()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun resetTodayStatistics() {
        val currentDate = dateFormat.format(Date())
        viewModel.deleteTodayRecords(currentDate)
        Toast.makeText(requireContext(), "Today's statistics reset", Toast.LENGTH_SHORT).show()
    }
    
    private fun showHistoryDialog() {
        val history = viewModel.history.value ?: emptyList()
        
        if (history.isEmpty()) {
            AlertDialog.Builder(requireContext())
                .setTitle("History")
                .setMessage("No history available yet. Start drinking water to see your progress!")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        
        val historyText = buildString {
            append("Last 7 days:\n\n")
            history.takeLast(7).forEach { entry: WaterIntakeDao.WaterIntakeHistory ->
                val date = formatDateDisplay(entry.dateString)
                val amount = entry.totalAmount ?: 0.0
                val goal = viewModel.goal.value ?: 2500.0
                val percentage = if (goal > 0) ((amount / goal) * 100).toInt() else 0
                val status = if (percentage >= 100) "✅" else "❌"
                append("$date: ${formatAmount(amount)} / ${formatAmount(goal)} $status\n")
            }
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Water Intake History")
            .setMessage(historyText)
            .setPositiveButton("OK", null)
            .show()
    }
    
    private fun updateProgress(currentAmount: Double) {
        val goal = viewModel.goal.value ?: 1.0
        val progress = if (goal > 0) {
            ((currentAmount / goal) * 100).toInt().coerceIn(0, 100)
        } else {
            0
        }
        binding.waterProgress.progress = progress
    }
    
    private fun formatAmount(ml: Double): String {
        return when {
            ml >= 1000 -> String.format("%.1f L", ml / 1000)
            else -> String.format("%.0f ml", ml)
        }
    }
    
    private fun formatTimeDisplay(timeStr: String): String {
        return try {
            val parts = timeStr.split(":")
            val hour = parts[0].toInt()
            val minute = parts[1].toInt()
            val amPm = if (hour >= 12) "PM" else "AM"
            val hour12 = if (hour > 12) hour - 12 else if (hour == 0) 12 else hour
            String.format("%d:%02d %s", hour12, minute, amPm)
        } catch (e: Exception) {
            timeStr
        }
    }
    
    private fun parseTimeString(timeStr: String): Pair<Int, Int> {
        return try {
            val parts = timeStr.split(":")
            Pair(parts[0].toInt(), parts[1].toInt())
        } catch (e: Exception) {
            Pair(8, 0)
        }
    }
    
    private fun formatDateDisplay(dateStr: String): String {
        return try {
            val date = dateFormat.parse(dateStr)
            SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
        } catch (e: Exception) {
            dateStr
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        @JvmStatic
        fun newInstance() = WaterIntakeFragment()
    }
}
