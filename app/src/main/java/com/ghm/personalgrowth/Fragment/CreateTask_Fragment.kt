
package com.ghm.personalgrowth.Fragment

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.CalendarWeekAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.Database.TaskDatabase
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.Services.ReminderForegroundService
import com.ghm.personalgrowth.databinding.FragmentCreateTaskBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CreateTask_Fragment : Fragment() {

    private var _binding: FragmentCreateTaskBinding? = null
    private val binding get() = _binding!!
    private var currentWeekStart: Calendar = Calendar.getInstance()
    private var selectedPosition = -1
    private lateinit var database: TaskDatabase
    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var speechIntent: Intent
    private lateinit var textToSpeech: TextToSpeech
    // Add these two variables
    private var isUpdateMode = false
    private var currentTaskId = -1



    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateTaskBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize Speech Recognition
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext())
        speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }

        // Initialize Text-to-Speech
        textToSpeech = TextToSpeech(requireContext()) { status ->
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech.language = Locale.US
            }
        }

        // Set initial visibility based on switch state
        binding.alertContent.visibility = if (binding.switch1.isChecked) View.VISIBLE else View.GONE

        // Set listener on the switch
        binding.switch1.setOnCheckedChangeListener { _, isChecked ->
            binding.alertContent.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

//        database = (requireActivity().application as MyApp).database
        database = (requireActivity().application as MyApp).taskDatabase
        binding.createTaskButton.setOnClickListener {
            saveTask()
        }

        binding.prevWeek.setOnClickListener {
            changeWeek(-1)
        }
        binding.nextWeek.setOnClickListener {
            changeWeek(1)
        }

        updateWeekView()

        binding.cardViewStartTime.setOnClickListener {
            showTimePickerDialog(binding.textViewStartTime)
        }
        binding.cardViewEndTime.setOnClickListener {
            showTimePickerDialog(binding.textViewEndTime)
        }
        binding.cardViewReminderTime.setOnClickListener {
            showTimePickerDialog(binding.textViewReminderTime)
        }

        if (savedInstanceState != null) {
            val isChecked = savedInstanceState.getBoolean("ALERT_SWITCH_STATE", false)
            binding.switch1.isChecked = isChecked
            binding.alertContent.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

// Check if we're in update mode (passed from navigation)
        arguments?.let { bundle ->
            currentTaskId = bundle.getInt("task_id", -1)
            isUpdateMode = currentTaskId != -1
        }
        // Initialize UI based on mode
        // Initialize UI based on mode
        if (isUpdateMode) {
            binding.textView8.text = "Update Task"
            binding.createTaskButton.text = "Update Task"
            binding.deleteTaskButton.visibility = View.VISIBLE
            loadTaskDetails()
        }
        binding.deleteTaskButton.setOnClickListener {
            deleteTask()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("ALERT_SWITCH_STATE", binding.switch1.isChecked)
    }
private fun loadTaskDetails() {
    lifecycleScope.launch {
        val task = withContext(Dispatchers.IO) {
            database.taskDao().getTaskById(currentTaskId)
        }

        task?.let {
            // 1. Load basic info
            binding.edtCreateNameId.setText(it.name)
            binding.edtCreateDescId.setText(it.description)

            // 2. Load times with proper formatting
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            it.startTime?.let { time ->
                binding.textViewStartTime.text = timeFormat.format(time)
            }
            it.endTime?.let { time ->
                binding.textViewEndTime.text = timeFormat.format(time)
            }
            it.reminderTime?.let { time ->
                binding.textViewReminderTime.text = timeFormat.format(time)
            }

            // 3. Load alert settings
            binding.switch1.isChecked = it.alertEnabled
            binding.reminderDurationEditText.setText(it.reminderDuration.toString())

            // 4. Load reminder type
            when (it.reminderType) {
                "Text" -> binding.radioText.isChecked = true
                "Voice" -> binding.radioVoice.isChecked = true
                else -> binding.radioText.isChecked = true // default
            }

            // 5. Handle the selected date - this is the most complex part
            it.selectedDate?.let { date ->
                // Set the current week to contain the task's date
                currentWeekStart.time = date

                // Calculate day of week (1=Sunday, 2=Monday,...7=Saturday)
                val dayOfWeek = Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_WEEK)

                // Convert to our position (0=Monday, 6=Sunday)
                selectedPosition = when (dayOfWeek) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    Calendar.SUNDAY -> 6
                    else -> -1
                }

                // Adjust week start to Monday of the same week
                currentWeekStart.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

                // Update the week view and highlight the selected day
                updateWeekView()

                // Highlight the selected day after the adapter is set
                binding.recyclerViewWeek.post {
                    (binding.recyclerViewWeek.adapter as? CalendarWeekAdapter)?.let { adapter ->
                        adapter.setSelectedPosition(selectedPosition)
                    }
                }
            }
        } ?: run {
            // Handle case where task wasn't found
            Toast.makeText(requireContext(), "Task not found", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }
}

    private fun showTimePickerDialog(timeTextView: TextView) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        TimePickerDialog(context, { _, selectedHour, selectedMinute ->
            val formattedTime = formatTime(selectedHour, selectedMinute)
            timeTextView.text = formattedTime
        }, hour, minute, false).show()
    }

    private fun formatTime(hourOfDay: Int, minute: Int): String {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
        calendar.set(Calendar.MINUTE, minute)

        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return timeFormat.format(calendar.time)
    }

    private fun changeWeek(offset: Int) {
        currentWeekStart.add(Calendar.WEEK_OF_YEAR, offset)
        updateWeekView()
    }

private fun updateWeekView() {
    val weekDates = getWeekDates(currentWeekStart)
    binding.weekRange.text = formatWeekRange(weekDates)

    binding.recyclerViewWeek.layoutManager = LinearLayoutManager(
        context,
        LinearLayoutManager.HORIZONTAL,
        false
    )

    binding.recyclerViewWeek.adapter = CalendarWeekAdapter(
        weekDates,
        selectedPosition, // Pass the current selected position
        { position ->
            selectedPosition = position
            (binding.recyclerViewWeek.adapter as? CalendarWeekAdapter)?.let {
                it.setSelectedPosition(position) // Only call once
            }
        }
    )
}    private fun getWeekDates(startDate: Calendar): List<Pair<String, String>> {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dateFormat = SimpleDateFormat("d MMM", Locale.getDefault())

        // Adjust the startDate to the beginning of the week (Monday)
        val adjustedStartDate = startDate.clone() as Calendar
        adjustedStartDate.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)

        return days.mapIndexed { index, day ->
            val calendar = adjustedStartDate.clone() as Calendar
            calendar.add(Calendar.DAY_OF_WEEK, index)
            day to dateFormat.format(calendar.time)
        }
    }

    private fun formatWeekRange(weekDates: List<Pair<String, String>>): String {
        val firstDate = weekDates.first().second
        val lastDate = weekDates.last().second

        // Extract month names from the date strings
        val firstMonth = firstDate.split(" ").last()
        val lastMonth = lastDate.split(" ").last()

        return if (firstMonth == lastMonth) {
            // Both dates are in the same month
            "$firstDate - $lastDate"
        } else {
            // Dates span across two months
            "$firstDate - $lastDate"
        }
    }

    private fun saveTask() {
        // Extract task details from UI
        val taskName = binding.edtCreateNameId.text.toString().trim()
        val taskDescription = binding.edtCreateDescId.text.toString().trim()
        val startTimeStr = binding.textViewStartTime.text.toString().trim()
        val endTimeStr = binding.textViewEndTime.text.toString().trim()
        val reminderTimeStr = binding.textViewReminderTime.text.toString().trim()
        val reminderDurationStr = binding.reminderDurationEditText.text.toString().trim()
        val reminderType = when (binding.reminderTypeGroup.checkedRadioButtonId) {
            R.id.radioText -> "Text"
            R.id.radioVoice -> "Voice"
            else -> null
        }

        // Parse selected date
        val selectedDate = if (selectedPosition != -1) {
            val adapter = binding.recyclerViewWeek.adapter as? CalendarWeekAdapter
            adapter?.getWeekDates()?.get(selectedPosition)?.second?.let {
                val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                val calendar = currentWeekStart.clone() as Calendar

                // Adjust to the beginning of the week (Monday) and then add the selected day
                calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                calendar.add(Calendar.DAY_OF_WEEK, selectedPosition)
                dateFormat.format(calendar.time).let { dateStr ->
                    dateFormat.parse(dateStr)
                }
            }
        } else {
            null
        }

        // Validate task name
        if (taskName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a task name", Toast.LENGTH_SHORT).show()
            return
        }

        // Validate selectedDate
        if (selectedDate == null) {
            Toast.makeText(requireContext(), "Please select a date", Toast.LENGTH_SHORT).show()
            return
        }

        // Parse start, end, and reminder times
        val startTime = parseTime(startTimeStr)
        val endTime = parseTime(endTimeStr)
        val reminderTime = parseTime(reminderTimeStr)

        // Combine selectedDate with startTime, endTime, and reminderTime to create DateTime objects
        val startDateTime = combineDateAndTime(selectedDate, startTime)
        val endDateTime = combineDateAndTime(selectedDate, endTime)
        val reminderDateTime = combineDateAndTime(selectedDate, reminderTime)

        // Current time for comparison
        val currentTime = Calendar.getInstance().time

        // Validation Checks
        if (startDateTime != null && startDateTime.before(currentTime)) {
            Toast.makeText(requireContext(), "Start time cannot be in the past", Toast.LENGTH_SHORT).show()
            return
        }

        if (endDateTime != null && endDateTime.before(currentTime)) {
            Toast.makeText(requireContext(), "End time cannot be in the past", Toast.LENGTH_SHORT).show()
            return
        }

        if (startDateTime != null && endDateTime != null && startDateTime.after(endDateTime)) {
            Toast.makeText(requireContext(), "End time must be after start time", Toast.LENGTH_SHORT).show()
            return
        }

        // Parse reminder duration (default to 0 if not provided)
        val reminderDuration = reminderDurationStr.toLongOrNull() ?: 0L // Duration in minutes


        val task = if (isUpdateMode) {
            Task(
                id = currentTaskId,
                name = taskName,
                description = taskDescription,
                startTime = startDateTime,
                endTime = endDateTime,
                alertEnabled = binding.switch1.isChecked,
                selectedDate = selectedDate,
                reminderTime = reminderDateTime,
                reminderDuration = reminderDuration,
                reminderType = reminderType,
                isCompleted = false // Reset completion status if updating
            )
        } else {
            Task(
                name = taskName,
                description = taskDescription,
                startTime = startDateTime,
                endTime = endDateTime,
                alertEnabled = binding.switch1.isChecked,
                selectedDate = selectedDate,
                reminderTime = reminderDateTime,
                reminderDuration = reminderDuration,
                reminderType = reminderType
            )
        }

        lifecycleScope.launch(Dispatchers.IO) {
            if (isUpdateMode) {
                database.taskDao().updateTask(task)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Task updated", Toast.LENGTH_SHORT).show()
                }
            } else {
                database.taskDao().insertTask(task)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Task saved", Toast.LENGTH_SHORT).show()
                }
            }


            // Schedule reminder if needed
            if (reminderDateTime != null) {
                val delay = reminderDateTime.time - Calendar.getInstance().time.time
                if (delay > 0) {
                    scheduleReminder(taskName, reminderDateTime, reminderType, reminderDuration)
                }
            }

            // Navigate back after saving/updating
            withContext(Dispatchers.Main) {
                findNavController().popBackStack()
            }
        }

    }
    private fun deleteTask() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                database.taskDao().deleteTaskById(currentTaskId)
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(requireContext(), "Task deleted", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }
    }
    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleReminder(taskName: String, reminderTime: Date, reminderType: String?, reminderDuration: Long) {
        val alarmManager = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancel any existing reminder for this task
        val cancelIntent = Intent(requireContext(), ReminderForegroundService::class.java)
        val cancelPendingIntent = PendingIntent.getService(
            requireContext(),
            taskName.hashCode(),
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(cancelPendingIntent)

        // Schedule new reminder if time is in future
        val currentTime = Calendar.getInstance().time
        if (reminderTime.after(currentTime)) {
            val serviceIntent = Intent(requireContext(), ReminderForegroundService::class.java).apply {
                putExtra("taskName", taskName)
                putExtra("reminderType", reminderType)
                putExtra("reminderDuration", reminderDuration * 60 * 1000L)
            }

            val pendingIntent = PendingIntent.getService(
                requireContext(),
                taskName.hashCode(),
                serviceIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime.time,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    reminderTime.time,
                    pendingIntent
                )
            }
        }
    }

    private fun combineDateAndTime(date: Date, timeValue: Date?): Date? {
        return if (timeValue != null) {
            val calendarDate = Calendar.getInstance().apply { time = date }
            val calendarTime = Calendar.getInstance().apply { time = timeValue }

            calendarDate.set(Calendar.HOUR_OF_DAY, calendarTime.get(Calendar.HOUR_OF_DAY))
            calendarDate.set(Calendar.MINUTE, calendarTime.get(Calendar.MINUTE))
            calendarDate.set(Calendar.SECOND, 0)
            calendarDate.set(Calendar.MILLISECOND, 0)
            calendarDate.time
        } else {
            null
        }
    }

    private fun parseTime(time: String): Date? {
        return try {
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            timeFormat.parse(time)
        } catch (e: Exception) {
            null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}