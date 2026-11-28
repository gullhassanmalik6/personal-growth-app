package com.ghm.personalgrowth.Fragment

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.ghm.personalgrowth.Adaptors.CalendarWeekAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentCreateTaskBinding
import com.ghm.personalgrowth.utils.ReminderAlarms
import com.ghm.personalgrowth.utils.TaskReminders
import com.ghm.personalgrowth.viewmodel.TaskViewModel
import com.ghm.personalgrowth.viewmodel.TaskViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CreateTask_Fragment : Fragment() {

    private var _binding: FragmentCreateTaskBinding? = null
    private val binding get() = _binding!!
    private lateinit var taskViewModel: TaskViewModel
    private var currentWeekStart: Calendar = Calendar.getInstance()
    private var selectedPosition = -1
    private var isUpdateMode = false
    private var currentTaskId = -1
    private var loadedTaskName: String? = null
    private var loadedIsCompleted = false
    private var loadedOnTimetable = false
    private var selectedCategory = Task.CATEGORY_PRODUCTIVITY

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
        val app = requireActivity().application as MyApp
        taskViewModel = ViewModelProvider(
            this,
            TaskViewModelFactory(app.taskDatabase)
        )[TaskViewModel::class.java]

        setupCategoryChips()
        binding.alertContent.visibility = if (binding.switch1.isChecked) View.VISIBLE else View.GONE
        binding.switch1.setOnCheckedChangeListener { _, isChecked ->
            binding.alertContent.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (isChecked) expandMoreOptions(true)
        }
        binding.moreOptionsToggle.setOnClickListener {
            expandMoreOptions(binding.moreOptionsSection.visibility != View.VISIBLE)
        }
        binding.imageView3.setOnClickListener { findNavController().navigateUp() }
        binding.createTaskButton.setOnClickListener { saveTask() }
        binding.prevWeek.setOnClickListener { changeWeek(-1) }
        binding.nextWeek.setOnClickListener { changeWeek(1) }
        binding.cardViewStartTime.setOnClickListener { showTimePickerDialog(binding.textViewStartTime) }
        binding.cardViewEndTime.setOnClickListener { showTimePickerDialog(binding.textViewEndTime) }
        binding.cardViewReminderTime.setOnClickListener {
            showTimePickerDialog(binding.textViewReminderTime)
        }
        updateWeekView()

        if (savedInstanceState != null) {
            val isChecked = savedInstanceState.getBoolean("ALERT_SWITCH_STATE", false)
            binding.switch1.isChecked = isChecked
            binding.alertContent.visibility = if (isChecked) View.VISIBLE else View.GONE
            selectedCategory = savedInstanceState.getString(KEY_CATEGORY, Task.CATEGORY_PRODUCTIVITY)
                ?: Task.CATEGORY_PRODUCTIVITY
            selectCategoryChip(selectedCategory)
        }

        arguments?.let { bundle ->
            currentTaskId = bundle.getInt("task_id", -1)
            isUpdateMode = currentTaskId != -1
        }
        if (isUpdateMode) {
            binding.textView8.text = getString(R.string.create_task_update_title)
            binding.createTaskButton.text = getString(R.string.create_task_update_title)
            binding.deleteTaskButton.visibility = View.VISIBLE
            loadTaskDetails()
        }
        binding.deleteTaskButton.setOnClickListener { deleteTask() }
    }

    private fun setupCategoryChips() {
        val group = binding.categoryChipGroup
        group.removeAllViews()
        Task.ALL_CATEGORIES.forEach { key ->
            group.addView(
                Chip(requireContext()).apply {
                    text = categoryLabel(key)
                    tag = key
                    isCheckable = true
                    isChecked = key == selectedCategory
                    setOnClickListener {
                        selectedCategory = key
                        selectCategoryChip(key)
                    }
                }
            )
        }
    }

    private fun selectCategoryChip(key: String) {
        selectedCategory = key
        for (i in 0 until binding.categoryChipGroup.childCount) {
            val chip = binding.categoryChipGroup.getChildAt(i) as? Chip ?: continue
            chip.isChecked = chip.tag == key
        }
    }

    private fun categoryLabel(key: String): String {
        return when (key) {
            Task.CATEGORY_HEALTH -> getString(R.string.plan_cat_health)
            Task.CATEGORY_NUTRITION -> getString(R.string.plan_cat_nutrition)
            Task.CATEGORY_WELLNESS -> getString(R.string.plan_cat_wellness)
            Task.CATEGORY_HABITS -> getString(R.string.plan_cat_habits)
            else -> getString(R.string.plan_cat_productivity)
        }
    }

    private fun expandMoreOptions(open: Boolean) {
        binding.moreOptionsSection.visibility = if (open) View.VISIBLE else View.GONE
        binding.moreOptionsToggle.setText(
            if (open) R.string.create_task_hide_options else R.string.create_task_more_options
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("ALERT_SWITCH_STATE", binding.switch1.isChecked)
        outState.putString(KEY_CATEGORY, selectedCategory)
    }

    private fun loadTaskDetails() {
        viewLifecycleOwner.lifecycleScope.launch {
            val task = taskViewModel.getTaskById(currentTaskId)
            val current = _binding ?: return@launch
            if (task == null) {
                Toast.makeText(requireContext(), R.string.create_task_not_found, Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
                return@launch
            }
            loadedTaskName = task.name
            loadedIsCompleted = task.isCompleted
            loadedOnTimetable = task.onTimetable
            selectCategoryChip(
                task.category.takeIf { it in Task.ALL_CATEGORIES } ?: Task.CATEGORY_PRODUCTIVITY
            )
            current.edtCreateNameId.setText(task.name)
            current.edtCreateDescId.setText(task.description)
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            task.startTime?.let { current.textViewStartTime.text = timeFormat.format(it) }
            task.endTime?.let { current.textViewEndTime.text = timeFormat.format(it) }
            task.reminderTime?.let { current.textViewReminderTime.text = timeFormat.format(it) }
            current.switch1.isChecked = task.alertEnabled
            if (task.alertEnabled) expandMoreOptions(true)
            current.reminderDurationEditText.setText(task.reminderDuration.toString())
            when (task.reminderType) {
                "Voice" -> current.radioVoice.isChecked = true
                else -> current.radioText.isChecked = true
            }
            task.selectedDate?.let { date ->
                currentWeekStart.time = date
                val dayOfWeek = Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_WEEK)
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
                currentWeekStart.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                updateWeekView()
                current.recyclerViewWeek.post {
                    (current.recyclerViewWeek.adapter as? CalendarWeekAdapter)
                        ?.setSelectedPosition(selectedPosition)
                }
            }
        }
    }

    private fun showTimePickerDialog(timeTextView: TextView) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            context,
            { _, selectedHour, selectedMinute ->
                timeTextView.text = formatTime(selectedHour, selectedMinute)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun formatTime(hourOfDay: Int, minute: Int): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
        }
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(calendar.time)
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
            selectedPosition
        ) { position ->
            selectedPosition = position
            (binding.recyclerViewWeek.adapter as? CalendarWeekAdapter)
                ?.setSelectedPosition(position)
        }
    }

    private fun getWeekDates(startDate: Calendar): List<Pair<String, String>> {
        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dateFormat = SimpleDateFormat("d MMM", Locale.getDefault())
        val adjustedStartDate = (startDate.clone() as Calendar).apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        return days.mapIndexed { index, day ->
            val calendar = (adjustedStartDate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_WEEK, index)
            }
            day to dateFormat.format(calendar.time)
        }
    }

    private fun formatWeekRange(weekDates: List<Pair<String, String>>): String {
        return "${weekDates.first().second} - ${weekDates.last().second}"
    }

    private fun saveTask() {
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

        val selectedDate = if (selectedPosition != -1) {
            val calendar = (currentWeekStart.clone() as Calendar).apply {
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                add(Calendar.DAY_OF_WEEK, selectedPosition)
            }
            calendar.time
        } else {
            null
        }

        if (taskName.isEmpty()) {
            Toast.makeText(requireContext(), R.string.create_task_name_required, Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedDate == null) {
            Toast.makeText(requireContext(), R.string.create_task_date_required, Toast.LENGTH_SHORT).show()
            return
        }

        val startDateTime = combineDateAndTime(selectedDate, parseTime(startTimeStr))
        val endDateTime = combineDateAndTime(selectedDate, parseTime(endTimeStr))
        val reminderDateTime = combineDateAndTime(selectedDate, parseTime(reminderTimeStr))
        val currentTime = Calendar.getInstance().time

        if (startDateTime != null && startDateTime.before(currentTime)) {
            Toast.makeText(requireContext(), R.string.create_task_start_past, Toast.LENGTH_SHORT).show()
            return
        }
        if (endDateTime != null && endDateTime.before(currentTime)) {
            Toast.makeText(requireContext(), R.string.create_task_end_past, Toast.LENGTH_SHORT).show()
            return
        }
        if (startDateTime != null && endDateTime != null && startDateTime.after(endDateTime)) {
            Toast.makeText(requireContext(), R.string.create_task_end_after_start, Toast.LENGTH_SHORT).show()
            return
        }

        val reminderDuration = reminderDurationStr.toLongOrNull() ?: 0L
        val task = Task(
            id = if (isUpdateMode) currentTaskId else 0,
            name = taskName,
            description = taskDescription,
            startTime = startDateTime,
            endTime = endDateTime,
            alertEnabled = binding.switch1.isChecked,
            selectedDate = selectedDate,
            reminderTime = reminderDateTime,
            reminderDuration = reminderDuration,
            reminderType = reminderType,
            isCompleted = if (isUpdateMode) loadedIsCompleted else false,
            category = selectedCategory,
            onTimetable = if (isUpdateMode) loadedOnTimetable else false
        )

        val appContext = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = taskViewModel.upsertTask(task)
            val armed = TaskReminders.sync(appContext, saved, previousName = loadedTaskName)
            Toast.makeText(
                requireContext(),
                if (isUpdateMode) R.string.create_task_updated else R.string.create_task_saved,
                Toast.LENGTH_SHORT
            ).show()
            if (armed) {
                ReminderAlarms.exactAlarmSettingsIntent(requireContext())?.let { settings ->
                    Toast.makeText(
                        requireContext(),
                        R.string.create_task_exact_alarm_hint,
                        Toast.LENGTH_LONG
                    ).show()
                    runCatching { startActivity(settings) }
                }
            }
            findNavController().popBackStack()
        }
    }

    private fun deleteTask() {
        val appContext = requireContext().applicationContext
        val taskId = currentTaskId
        val name = loadedTaskName ?: binding.edtCreateNameId.text?.toString()
        viewLifecycleOwner.lifecycleScope.launch {
            TaskReminders.cancel(appContext, taskId, name)
            taskViewModel.deleteTaskById(taskId)
            Toast.makeText(requireContext(), R.string.create_task_deleted, Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    private fun combineDateAndTime(date: Date, timeValue: Date?): Date? {
        if (timeValue == null) return null
        val calendarDate = Calendar.getInstance().apply { time = date }
        val calendarTime = Calendar.getInstance().apply { time = timeValue }
        calendarDate.set(Calendar.HOUR_OF_DAY, calendarTime.get(Calendar.HOUR_OF_DAY))
        calendarDate.set(Calendar.MINUTE, calendarTime.get(Calendar.MINUTE))
        calendarDate.set(Calendar.SECOND, 0)
        calendarDate.set(Calendar.MILLISECOND, 0)
        return calendarDate.time
    }

    private fun parseTime(time: String): Date? {
        return try {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).parse(time)
        } catch (_: Exception) {
            null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_CATEGORY = "SELECTED_CATEGORY"
    }
}
