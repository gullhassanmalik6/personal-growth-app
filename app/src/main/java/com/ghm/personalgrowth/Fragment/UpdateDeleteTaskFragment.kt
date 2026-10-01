package com.ghm.personalgrowth.Fragment

import android.app.TimePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Adaptors.CalendarWeekAdapter
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.Database.TaskDatabase
import com.ghm.personalgrowth.R
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ghm.personalgrowth.Services.ReminderForegroundService

class UpdateDeleteTaskFragment : Fragment(R.layout.fragment_update_delete_task) {

    private lateinit var taskDatabase: TaskDatabase
    private var taskId: Int = 0

    private lateinit var recyclerViewWeek: RecyclerView
    private lateinit var weekRangeTextView: TextView
    private var currentWeekStart: Calendar = Calendar.getInstance()
    private var selectedPosition = -1
    private lateinit var startTimeTextView: TextView
    private lateinit var endTimeTextView: TextView
    private lateinit var reminderTimeTextView: TextView // New field for reminder time
    private lateinit var reminderDurationEditText: EditText // Field for reminder duration
    private var reminderType: String? = null // Variable for reminder type

    // Declare the switch and alert content view
    private lateinit var switchAlert: SwitchMaterial
    private lateinit var alertContent: View // Replace View with the actual type if needed

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        reminderDurationEditText = view.findViewById(R.id.reminderDurationEditText)


        taskDatabase = TaskDatabase.getDatabase(requireContext())

        taskId = arguments?.getInt("task_id") ?: run {
            Log.e("UpdateDeleteTaskFragment", "No task ID found in arguments")
            findNavController().popBackStack()
            return
        }

        loadTaskDetails()

        view.findViewById<Button>(R.id.deleteTaskButton).setOnClickListener {
            deleteTask()
        }

        view.findViewById<Button>(R.id.updateTaskButton).setOnClickListener {
            updateTask()
        }

        recyclerViewWeek = view.findViewById(R.id.recycler_view_week)
        weekRangeTextView = view.findViewById(R.id.week_range)
        startTimeTextView = view.findViewById(R.id.textView_start_time)
        endTimeTextView = view.findViewById(R.id.textView_end_time)
        reminderTimeTextView = view.findViewById(R.id.textView_reminder_time) // Initialize reminder time TextView
//        reminderDurationEditText = view.findViewById(R.id.reminderDuration) // Initialize reminder duration EditText


        // Initialize the switch and alert content view
        switchAlert = view.findViewById(R.id.switch1) // Replace with the actual ID of your Switch
        alertContent = view.findViewById(R.id.alertContent) // Replace with the actual ID of the view you want to toggle

        // Set initial visibility based on switch state
        alertContent.visibility = if (switchAlert.isChecked) View.VISIBLE else View.GONE

        // Set listener on the switch
        switchAlert.setOnCheckedChangeListener { _, isChecked ->
            alertContent.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        view.findViewById<ImageView>(R.id.prev_week).setOnClickListener {
            changeWeek(-1)
        }
        view.findViewById<ImageView>(R.id.next_week).setOnClickListener {
            changeWeek(1)
        }

        view.findViewById<CardView>(R.id.cardView_start_time).setOnClickListener {
            showTimePickerDialog(startTimeTextView)
        }
        view.findViewById<CardView>(R.id.cardView_end_time).setOnClickListener {
            showTimePickerDialog(endTimeTextView)
        }
        view.findViewById<CardView>(R.id.cardView_reminder_time).setOnClickListener { // Add time picker for reminder
            showTimePickerDialog(reminderTimeTextView)
        }

        // Set reminder type based on user selection (assuming you have radio buttons)
        view.findViewById<RadioButton>(R.id.radioText).setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) reminderType = "Text"
        }
        view.findViewById<RadioButton>(R.id.radioVoice).setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) reminderType = "Voice"
        }

        updateWeekView()
    }

    private fun loadTaskDetails() {
        lifecycleScope.launch {

            val task = withContext(Dispatchers.IO) { taskDatabase.taskDao().getTaskById(taskId) }
            task?. let {
                view?.findViewById<EditText>(R.id.edtCreate_name_id)?.setText(it.name)
                view?.findViewById<EditText>(R.id.edtCreate_desc_id)?.setText(it.description)

                val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
                view?.findViewById<TextView>(R.id.textView_start_time)?.text = it.startTime?.let { timeFormat.format(it) } ?: "No Start Time"
                view?.findViewById<TextView>(R.id.textView_end_time)?.text = it.endTime?.let { timeFormat.format(it) } ?: "No End Time"
                reminderTimeTextView.text = it.reminderTime?.let { timeFormat.format(it) } ?: "No Reminder Time" // Set reminder time
               // reminderDurationEditText.setText(it.reminderDuration.toString()) // Set reminder duration
                reminderDurationEditText.setText(task.reminderDuration.toString())

                view?.findViewById<SwitchMaterial>(R.id.switch1)?.isChecked = it.alertEnabled
                view?.findViewById<SwitchMaterial>(R.id.taskCompletion)?.isChecked = it.isCompleted

                it.selectedDate?.let { date ->
                    val calendar = Calendar.getInstance()
                    calendar.time = date
                    currentWeekStart.time = calendar.time

                    selectedPosition = when (calendar.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.MONDAY -> 0
                        Calendar.TUESDAY -> 1
                        Calendar.WEDNESDAY -> 2
                        Calendar.THURSDAY -> 3
                        Calendar.FRIDAY -> 4
                        Calendar.SATURDAY -> 5
                        Calendar.SUNDAY -> 6
                        else -> -1
                    }
                    updateWeekView()
                }
            } ?: run {
                Log.d("UpdateDeleteTaskFragment", "Task not found with ID: $taskId")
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
        weekRangeTextView.text = formatWeekRange(weekDates)

        recyclerViewWeek.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        recyclerViewWeek.adapter = CalendarWeekAdapter(weekDates) { position ->
            val previousPosition = selectedPosition
            selectedPosition = position
            recyclerViewWeek.adapter?.notifyItemChanged(previousPosition)
            recyclerViewWeek.adapter?.notifyItemChanged(selectedPosition)
        }
        recyclerViewWeek.scrollToPosition(selectedPosition)
    }

    private fun getWeekDates(startDate: Calendar): List<Pair<String, String>> {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

        return days.mapIndexed { index, day ->
            val calendar = startDate.clone() as Calendar
            calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            calendar.add(Calendar.DAY_OF_WEEK, index)
            day to dateFormat.format(calendar.time)
        }
    }

    private fun formatWeekRange(weekDates: List<Pair<String, String>>): String {
        val firstDate = weekDates.first().second
        val lastDate = weekDates.last().second

        return if (firstDate.takeLast(6) == lastDate.takeLast(6)) { // Compare day and month
            "$firstDate - ${lastDate.takeLast(6)}"
        } else {
            "$firstDate - $lastDate"
        }
    }

    private fun parseTime(timeString: String): Date? {
        return try {
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            timeFormat.parse(timeString)
        } catch (e: Exception) {
            null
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

private fun updateTask() {
    val updatedTaskName = view?.findViewById<EditText>(R.id.edtCreate_name_id)?.text.toString().trim()
    val updatedDescription = view?.findViewById<EditText>(R.id.edtCreate_desc_id)?.text.toString().trim()
    val updatedStartTimeString = startTimeTextView.text.toString().trim()
    val updatedEndTimeString = endTimeTextView.text.toString().trim()
    val updatedReminderTimeString = reminderTimeTextView.text.toString().trim() // Get reminder time string
    val reminderDurationStr = view?.findViewById<EditText>(R.id.reminderDurationEditText)?.text.toString().trim() // Add this EditText in your UI


    val updatedStartTime = parseTime(updatedStartTimeString)
    val updatedEndTime = parseTime(updatedEndTimeString)
    val updatedReminderTime = parseTime(updatedReminderTimeString) // Parse reminder time

    val alertEnabled = view?.findViewById<SwitchMaterial>(R.id.switch1)?.isChecked ?: false
    val isCompleted = view?.findViewById<SwitchMaterial>(R.id.taskCompletion)?.isChecked ?: false

    val selectedDate = if (selectedPosition != -1) {
        val calendar = Calendar.getInstance()
        calendar.time = currentWeekStart.time
        selectedPosition = when (selectedPosition) {
            in 0..6 -> selectedPosition
            else -> 0
        }
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        calendar.add(Calendar.DAY_OF_WEEK, selectedPosition)
        calendar.time
    } else {
        null
    }

    // Combine selectedDate with updatedStartTime, updatedEndTime, and updatedReminderTime
    val combinedStartTime = if (selectedDate != null && updatedStartTime != null) {
        combineDateAndTime(selectedDate, updatedStartTime)
    } else {
        null
    }

    val combinedEndTime = if (selectedDate != null && updatedEndTime != null) {
        combineDateAndTime(selectedDate, updatedEndTime)
    } else {
        null
    }

    val combinedReminderTime = if (selectedDate != null && updatedReminderTime != null) {
        combineDateAndTime(selectedDate, updatedReminderTime)
    } else {
        null
    }

    // Log combined times for debugging
    Log.d("UpdateDeleteTaskFragment", "Combined Start Time: $combinedStartTime")
    Log.d("UpdateDeleteTaskFragment", "Combined End Time: $combinedEndTime")
    Log.d("UpdateDeleteTaskFragment", "Combined Reminder Time: $combinedReminderTime")

    // Validation Checks
    val currentTime = Calendar.getInstance().time

    if (combinedStartTime != null && combinedStartTime.before(currentTime)) {
        Toast.makeText(requireContext(), "Start time cannot be in the past", Toast.LENGTH_SHORT).show()
        return
    }

    if (combinedEndTime != null && combinedEndTime.before(currentTime)) {
        Toast.makeText(requireContext(), "End time cannot be in the past", Toast.LENGTH_SHORT).show()
        return
    }

    if (combinedStartTime != null && combinedEndTime != null && combinedStartTime.after(combinedEndTime)) {
        Toast.makeText(requireContext(), "End time must be after start time", Toast.LENGTH_SHORT).show()
        return
    }
    val reminderDuration = reminderDurationStr.toLongOrNull() ?: 0L // Duration in minutes

    val updatedTask = Task(
        id = taskId,
        name = updatedTaskName,
        description = updatedDescription,
        startTime = combinedStartTime,
        endTime = combinedEndTime,
        reminderTime = combinedReminderTime,
        reminderType = reminderType,
        alertEnabled = alertEnabled,
        selectedDate = selectedDate,
        isCompleted = isCompleted,
        reminderDuration = reminderDuration
    )

    lifecycleScope.launch {
        withContext(Dispatchers.IO) {
            taskDatabase.taskDao().updateTask(updatedTask)
            Log.d("UpdateDeleteTaskFragment", "Task updated successfully")
        }

        // Schedule the new reminder if alert is enabled
        if (alertEnabled && combinedReminderTime != null) {
            scheduleReminder(updatedTaskName, combinedReminderTime, reminderType, reminderDuration)
        }

        // Set fragment result to notify Todo_mainFragment to refresh
        setFragmentResult("task_update_key", Bundle())
        findNavController().popBackStack()
    }

}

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




    private fun deleteTask() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                taskDatabase.taskDao().deleteTaskById(taskId)
                Log.d("UpdateDeleteTaskFragment", "Task deleted with ID: $taskId")
            }
            // Set fragment result to notify Todo_mainFragment to refresh
            setFragmentResult("task_delete_key", Bundle())
            findNavController().popBackStack()
        }
    }
}