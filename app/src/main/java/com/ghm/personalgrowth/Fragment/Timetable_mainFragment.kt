package com.ghm.personalgrowth.Fragment

import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.observe
import com.ghm.personalgrowth.AddEventDialogFragment
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.TimeSlotCell
import com.ghm.personalgrowth.databinding.FragmentTimetableMainBinding
import com.ghm.personalgrowth.model.TimetableEvent
import com.ghm.personalgrowth.viewmodel.TimetableViewModel
import java.text.SimpleDateFormat
import java.util.*

class Timetable_mainFragment : Fragment() {
    private val TAG = "TimetableFragment"
    private var _binding: FragmentTimetableMainBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: TimetableViewModel
    private val daysOfWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    private val timeSlots = mutableListOf<String>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTimetableMainBinding.inflate(inflater, container, false)
        viewModel = ViewModelProvider(this).get(TimetableViewModel::class.java)
        Log.d(TAG, "onCreateView: Initializing fragment")
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d(TAG, "onViewCreated: Setting up UI")
        loadTimeSlots()
        setupWeekHeader()

        viewModel.events.observe(viewLifecycleOwner) { events ->
            Log.d(TAG, "Events received from ViewModel: $events")
            refreshTimetableGrid(events)
        }

        binding.btnAddGoal.setOnClickListener {
            Log.d(TAG, "btnAddGoal clicked: Showing time slot dialog")
            showAddTimeSlotDialog()
        }

        binding.btnDeleteAll.setOnClickListener {
            Log.d(TAG, "btnDeleteAll clicked: Showing delete confirmation")
            showDeleteConfirmationDialog()
        }

        Log.d(TAG, "Loading initial events")
        viewModel.loadEventsForWeek()
    }

    private fun setupWeekHeader() {
        binding.weekHeader.text = "Weekly Timetable"
        val headerRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        headerRow.addView(createHeaderCell("Time"))
        daysOfWeek.forEach { day ->
            headerRow.addView(createHeaderCell(day))
        }
        headerRow.addView(createHeaderCell(""))
        binding.timeTableGrid.addView(headerRow)
        Log.d(TAG, "setupWeekHeader: Header row added with days: $daysOfWeek and delete column")
    }

    private fun loadTimeSlots() {
        val sharedPrefs = requireContext().getSharedPreferences("TimetablePrefs", Context.MODE_PRIVATE)
        val savedTimeSlots = sharedPrefs.getString("timeSlots", "")?.split(",")?.filter { it.isNotBlank() }
        timeSlots.clear()
        if (!savedTimeSlots.isNullOrEmpty()) {
            timeSlots.addAll(savedTimeSlots)
            timeSlots.sortBy { parseTime(it) }
        }
        if (timeSlots.isEmpty()) {
            timeSlots.add("8:00 AM")
        }
        Log.d(TAG, "loadTimeSlots: Loaded timeSlots: $timeSlots")
    }

    private fun saveTimeSlots() {
        val sharedPrefs = requireContext().getSharedPreferences("TimetablePrefs", Context.MODE_PRIVATE)
        with(sharedPrefs.edit()) {
            putString("timeSlots", timeSlots.joinToString(","))
            apply()
        }
        Log.d(TAG, "saveTimeSlots: Saved timeSlots: $timeSlots")
    }

    private fun parseTime(time: String): Long {
        return try {
            val format = SimpleDateFormat("hh:mm a", Locale.getDefault())
            format.parse(time)?.time ?: 0L
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing time: $time", e)
            0L
        }
    }

    private fun showAddTimeSlotDialog() {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                val hour12 = if (hourOfDay > 12) hourOfDay - 12 else if (hourOfDay == 0) 12 else hourOfDay
                val amPm = if (hourOfDay >= 12) "PM" else "AM"
                val newTime = String.format("%02d:%02d %s", hour12, minute, amPm)
                Log.d(TAG, "showAddTimeSlotDialog: Selected time: $newTime")
                if (!timeSlots.contains(newTime)) {
                    timeSlots.add(newTime)
                    timeSlots.sortBy { parseTime(it) }
                    saveTimeSlots()
                    Log.d(TAG, "showAddTimeSlotDialog: Added new time slot: $newTime, sorted timeSlots: $timeSlots")
                    viewModel.loadEventsForWeek()
                } else {
                    Log.d(TAG, "showAddTimeSlotDialog: Time slot already exists: $newTime")
                    Toast.makeText(requireContext(), "Time slot $newTime already exists", Toast.LENGTH_SHORT).show()
                }
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun showEditTimeSlotDialog(oldTime: String) {
        val calendar = Calendar.getInstance()
        try {
            val format = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val date = format.parse(oldTime)
            if (date != null) {
                calendar.time = date
            }
        } catch (e: Exception) {
            Log.e(TAG, "showEditTimeSlotDialog: Error parsing old time $oldTime", e)
        }

        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                val hour12 = if (hourOfDay > 12) hourOfDay - 12 else if (hourOfDay == 0) 12 else hourOfDay
                val amPm = if (hourOfDay >= 12) "PM" else "AM"
                val newTime = String.format("%02d:%02d %s", hour12, minute, amPm)
                Log.d(TAG, "showEditTimeSlotDialog: Selected new time: $newTime for old time: $oldTime")

                if (newTime == oldTime) {
                    Log.d(TAG, "showEditTimeSlotDialog: New time same as old time: $newTime")
                    Toast.makeText(requireContext(), "No change made to time slot", Toast.LENGTH_SHORT).show()
                    return@TimePickerDialog
                }

                if (!timeSlots.contains(newTime)) {
                    updateTimeSlot(oldTime, newTime)
                    Log.d(TAG, "showEditTimeSlotDialog: Updated time slot from $oldTime to $newTime, sorted timeSlots: $timeSlots")
                    Toast.makeText(requireContext(), "Time slot updated to $newTime", Toast.LENGTH_SHORT).show()
                } else {
                    Log.d(TAG, "showEditTimeSlotDialog: Time slot $newTime already exists")
                    Toast.makeText(requireContext(), "Time slot $newTime already exists", Toast.LENGTH_SHORT).show()
                }
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun refreshTimetableGrid(events: List<TimetableEvent>) {
        Log.d(TAG, "refreshTimetableGrid: Rebuilding grid with ${events.size} events and ${timeSlots.size} time slots")
        binding.timeTableGrid.removeAllViews()
        setupWeekHeader()

        timeSlots.forEachIndexed { index, time ->
            val timeRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            timeRow.addView(createTimeCell(time))

            daysOfWeek.forEach { day ->
                val event = events.find { it.day == day && it.rowIndex == index }
                Log.d(TAG, "Checking for event at row $index on $day: ${event?.title}")
                TimeSlotCell(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        120.dpToPx(),
                        60.dpToPx()
                    ).apply {
                        setMargins(2.dpToPx(), 2.dpToPx(), 2.dpToPx(), 2.dpToPx())
                    }
                    event?.let { setEvent(it) }
                    setOnClickListener {
                        if (event != null) {
                            Log.d(TAG, "Clicked cell with event: ${event.title}")
                            showEditEventDialog(event)
                        } else {
                            Log.d(TAG, "Clicked empty cell at row $index on $day")
                            showAddEventDialog(time, day, index)
                        }
                    }
                }.also { timeRow.addView(it) }
            }

            ImageView(requireContext()).apply {
                setImageResource(R.drawable.delete)
                layoutParams = LinearLayout.LayoutParams(
                    40.dpToPx(),
                    60.dpToPx()
                ).apply {
                    setMargins(2.dpToPx(), 2.dpToPx(), 2.dpToPx(), 2.dpToPx())
                }
                contentDescription = "Delete time slot $time"
                setOnClickListener {
                    Log.d(TAG, "refreshTimetableGrid: Delete icon clicked for time slot $time")
                    showDeleteTimeSlotDialog(time, events)
                }
            }.also { timeRow.addView(it) }

            binding.timeTableGrid.addView(timeRow)
        }
        Log.d(TAG, "refreshTimetableGrid: Grid rebuild complete")
    }

    private fun showAddEventDialog(time: String, day: String, rowIndex: Int) {
        val dialog = AddEventDialogFragment(time, day, rowIndex).apply {
            setOnEventSavedListener(object : AddEventDialogFragment.OnEventSavedListener {
                override fun onEventSaved(event: TimetableEvent) {
                    Log.d(TAG, "Event saved: ${event.title} at ${event.startTime} on ${event.day} in row ${event.rowIndex}")
                    viewModel.insertEvent(event)
                }
            })
        }
        dialog.show(parentFragmentManager, "AddEventDialog")
        Log.d(TAG, "showAddEventDialog: Opened dialog for $time on $day in row $rowIndex")
    }

    private fun showEditEventDialog(event: TimetableEvent) {
        val dialog = AddEventDialogFragment(event.startTime, event.day, event.rowIndex, event).apply {
            setOnEventSavedListener(object : AddEventDialogFragment.OnEventSavedListener {
                override fun onEventSaved(updatedEvent: TimetableEvent) {
                    Log.d(TAG, "Event updated: ${updatedEvent.title} at ${updatedEvent.startTime} on ${updatedEvent.day} in row ${updatedEvent.rowIndex}")
                    viewModel.updateEvent(updatedEvent)
                }
            })
            setOnDeleteListener(object : AddEventDialogFragment.OnDeleteListener {
                override fun onDelete() {
                    Log.d(TAG, "Event deleted: ${event.title}")
                    viewModel.deleteEvent(event)
                }
            })
        }
        dialog.show(parentFragmentManager, "EditEventDialog")
        Log.d(TAG, "showEditEventDialog: Opened dialog for event ${event.title}")
    }

    private fun showDeleteConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete All Events")
            .setMessage("Are you sure you want to delete all events?")
            .setPositiveButton("Delete") { _, _ ->
                Log.d(TAG, "showDeleteConfirmationDialog: Deleting all events")
                viewModel.deleteAllEvents()
                timeSlots.clear()
                timeSlots.add("8:00 AM")
                saveTimeSlots()
                viewModel.loadEventsForWeek()
            }
            .setNegativeButton("Cancel") { _, _ ->
                Log.d(TAG, "showDeleteConfirmationDialog: Cancelled")
            }
            .show()
    }

    private fun showDeleteTimeSlotDialog(time: String, events: List<TimetableEvent>) {
        val rowIndex = timeSlots.indexOf(time)
        val eventsInTimeSlot = events.filter { it.rowIndex == rowIndex }
        Log.d(TAG, "showDeleteTimeSlotDialog: Checking time slot $time, found ${eventsInTimeSlot.size} events")

        val message = if (eventsInTimeSlot.isEmpty()) {
            "This time slot ($time) is empty. Delete it?"
        } else if (eventsInTimeSlot.size == 1) {
            "This time slot ($time) contains 1 task. Deleting it will remove the task. Continue?"
        } else {
            "This time slot ($time) contains ${eventsInTimeSlot.size} tasks. Deleting it will remove all tasks. Continue?"
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Delete Time Slot")
            .setMessage(message)
            .setPositiveButton("Delete") { _, _ ->
                Log.d(TAG, "showDeleteTimeSlotDialog: Confirmed deletion of time slot $time")
                deleteTimeSlot(time)
            }
            .setNegativeButton("Cancel") { _, _ ->
                Log.d(TAG, "showDeleteTimeSlotDialog: Deletion of time slot $time cancelled")
                Toast.makeText(requireContext(), "Deletion cancelled", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun deleteTimeSlot(time: String) {
        Log.d(TAG, "deleteTimeSlot: Processing time slot $time")
        if (timeSlots.size <= 1) {
            Log.d(TAG, "deleteTimeSlot: Cannot delete last time slot $time")
            Toast.makeText(requireContext(), "Cannot delete the last time slot", Toast.LENGTH_SHORT).show()
            return
        }
        val rowIndex = timeSlots.indexOf(time)
        val eventsToDelete = viewModel.events.value?.filter { it.rowIndex == rowIndex } ?: emptyList()
        eventsToDelete.forEach { event ->
            Log.d(TAG, "deleteTimeSlot: Deleting event ${event.title} at ${event.startTime} on ${event.day}")
            viewModel.deleteEvent(event)
        }
        timeSlots.remove(time)
        saveTimeSlots()
        Log.d(TAG, "deleteTimeSlot: Updated timeSlots: $timeSlots")
        viewModel.loadEventsForWeek()
        Toast.makeText(requireContext(), "Time slot $time deleted", Toast.LENGTH_SHORT).show()
    }

    private fun updateTimeSlot(oldTime: String, newTime: String) {
        val rowIndex = timeSlots.indexOf(oldTime)
        timeSlots[rowIndex] = newTime
        timeSlots.sortBy { parseTime(it) }
        saveTimeSlots()
        viewModel.loadEventsForWeek()
    }

    private fun createHeaderCell(text: String): TextView {
        return TextView(requireContext()).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextAppearance(androidx.appcompat.R.style.TextAppearance_AppCompat_Subhead)
            setTextColor(ContextCompat.getColor(context, R.color.background_color))
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                if (text.isEmpty()) 40.dpToPx() else 120.dpToPx(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            background = ContextCompat.getDrawable(context, R.drawable.table_cell_border)
        }.also {
            Log.d(TAG, "createHeaderCell: Created header for $text")
        }
    }

    private fun createTimeCell(time: String): TextView {
        return TextView(requireContext()).apply {
            this.text = time
            gravity = Gravity.CENTER or Gravity.END
            setTextAppearance(androidx.appcompat.R.style.TextAppearance_AppCompat_Small)
            setTextColor(ContextCompat.getColor(context, R.color.iphone_text_black))
            setPadding(0, 0, 8.dpToPx(), 0)
            layoutParams = LinearLayout.LayoutParams(
                80.dpToPx(),
                60.dpToPx()
            ).apply {
                setMargins(2.dpToPx(), 2.dpToPx(), 2.dpToPx(), 2.dpToPx())
            }
            background = ContextCompat.getDrawable(context, R.drawable.iphone_time_cell_bg)
            setOnClickListener {
                Log.d(TAG, "createTimeCell: Clicked time cell $time")
                showEditTimeSlotDialog(time)
            }
        }.also {
            Log.d(TAG, "createTimeCell: Created time cell for $time")
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        Log.d(TAG, "onDestroyView: Cleaning up")
        _binding = null
    }
}