

//package com.ghm.personalgrowth.Fragment

/*
class Create_timeTableFragment : Fragment() {

    private var _binding: FragmentCreateTimeTableBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateTimeTableBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Add the header row with time and 7 days
        addHeaderRow()

        setupListeners()
    }

    private fun setupListeners() {
        binding.addRowButton.setOnClickListener {
            addNewRow()
        }

        binding.saveButton.setOnClickListener {
            saveTimeTableEntries()
            Toast.makeText(context, "Time Table Saved", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addHeaderRow() {
        val headerRow = TableRow(context)

        // Add Time Column
        val timeTextView = TextView(context).apply {
            text = "Time"
            gravity = android.view.Gravity.CENTER
            setPadding(16, 16, 16, 16)
            background = context?.getDrawable(R.drawable.table_cell_border)
            textSize = 16f
        }
        headerRow.addView(timeTextView)

        // Add Days of the Week Columns (Monday to Sunday)
        val daysOfWeek = arrayOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        for (day in daysOfWeek) {
            val dayTextView = TextView(context).apply {
                text = day
                gravity = android.view.Gravity.CENTER
                setPadding(16, 16, 16, 16)
                background = context?.getDrawable(R.drawable.table_cell_border)
                textSize = 14f
            }
            headerRow.addView(dayTextView)
        }

        binding.tableLayout.addView(headerRow)
    }

    private fun addNewRow() {
        val newRow = TableRow(context)
        newRow.layoutParams = TableRow.LayoutParams(
            TableRow.LayoutParams.MATCH_PARENT,
            TableRow.LayoutParams.WRAP_CONTENT
        )

        // Add a TextView for the time column
        val timeTextView = TextView(context).apply {
            text = "New Time"
            gravity = android.view.Gravity.CENTER
            setPadding(16, 16, 16, 16)
            background = context?.getDrawable(R.drawable.table_cell_border)
            textSize = 16f
            setOnClickListener {
                showTimePickerDialog(this)
            }
        }
        newRow.addView(timeTextView)

        // Add EditTexts for each day column
        for (i in 1..7) { // 7 days
            val taskEditText = EditText(context).apply {
                hint = "Task"
                gravity = android.view.Gravity.CENTER
                setPadding(16, 16, 16, 16)
                background = context?.getDrawable(R.drawable.table_cell_border)
                textSize = 14f
                setTextColor(resources.getColor(R.color.black))
            }
            newRow.addView(taskEditText)
        }

        binding.tableLayout.addView(newRow)
    }

    private fun showTimePickerDialog(textView: TextView) {
        val calendar = Calendar.getInstance()
        val timePickerDialog = TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val time = String.format("%02d:%02d", hourOfDay, minute)
                textView.text = time
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        )
        timePickerDialog.show()
    }

    private fun saveTimeTableEntries() {
        lifecycleScope.launch {
            val database = TimeTableDatabase.getInstance(requireContext())
            val timeTableDao = database.timeTableDao()

            for (i in 1 until binding.tableLayout.childCount) { // Skip header row (index 0)
                val row = binding.tableLayout.getChildAt(i) as TableRow
                val timeTextView = row.getChildAt(0) as TextView // "Time" column is always a TextView
                val time = timeTextView.text.toString()

                for (j in 1 until row.childCount) { // Start from column 1 to 7 (days of the week)
                    val view = row.getChildAt(j)

                    // Check if the view is an EditText before casting
                    if (view is EditText) {
                        val task = view.text.toString()

                        if (task.isNotBlank()) { // Only save non-empty tasks
                            val timeTable = TimeTable(
                                time = time,
                                task = task,
                                day = getDayFromColumnIndex(j)
                            )
                            timeTableDao.insert(timeTable)
                        }
                    }
                }
            }
        }
    }

    private fun getDayFromColumnIndex(index: Int): String {
        return when (index) {
            1 -> "Monday"
            2 -> "Tuesday"
            3 -> "Wednesday"
            4 -> "Thursday"
            5 -> "Friday"
            6 -> "Saturday"
            7 -> "Sunday"
            else -> "Unknown"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}*/



/*
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.ghm.personalgrowth.*
import com.ghm.personalgrowth.Database.TimeTableDatabase
import com.ghm.personalgrowth.databinding.FragmentCreateTimeTableBinding
import com.ghm.personalgrowth.model.TimetableEvent
import com.ghm.personalgrowth.model.WeekData
import com.ghm.personalgrowth.utils.toTimeTableEntity
import kotlinx.coroutines.launch

class Create_timeTableFragment : Fragment() {
    private var _binding: FragmentCreateTimeTableBinding? = null
    private val binding get() = _binding!!
    private lateinit var currentWeek: WeekData

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateTimeTableBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currentWeek = WeekData.createCurrentWeek()
        setupWeekHeader()
        setupTimeTableGrid()
        setupListeners()
    }

    private fun setupWeekHeader() {
        binding.weekHeader.text = currentWeek.rangeString
    }

    private fun setupTimeTableGrid() {
        binding.timeTableGrid.removeAllViews()

        // Create header row
        val headerRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Add empty corner cell
        headerRow.addView(createHeaderCell(""))

        // Add day headers
        currentWeek.dates.forEachIndexed { index, date ->
            headerRow.addView(createHeaderCell(date))
        }

        binding.timeTableGrid.addView(headerRow)

        // Create time slots
        val timeSlots = listOf("8:00 AM", "9:30 AM", "11:00 AM", "12:30 PM", "1:30 PM", "3:00 PM")

        timeSlots.forEachIndexed { timeIndex, time ->
            val timeRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            // Add time label
            timeRow.addView(createTimeCell(time))

            // Add cells for each day
            currentWeek.dates.forEachIndexed { dayIndex, date ->
                val cell = TimeSlotCell(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        120.dpToPx(),
                        60.dpToPx()
                    ).apply {
                        setMargins(2.dpToPx(), 2.dpToPx(), 2.dpToPx(), 2.dpToPx())
                    }
                    setOnClickListener { showAddEventDialog(time, date) }
                }
                timeRow.addView(cell)
            }

            binding.timeTableGrid.addView(timeRow)
        }
    }

    private fun showAddEventDialog(time: String, date: String) {
        val dialog = AddEventDialogFragment(time, date).apply {
            setOnEventSavedListener(object : AddEventDialogFragment.OnEventSavedListener {
                override fun onEventSaved(event: TimetableEvent) {
                    lifecycleScope.launch {
                        TimeTableDatabase.getInstance(requireContext())
                            .timeTableDao()
                            .insert(event.toTimeTableEntity())
                        updateTimeSlot(event, time, date)
                    }
                }
            })
        }
        dialog.show(parentFragmentManager, "AddEventDialog")
    }

    private fun updateTimeSlot(event: TimetableEvent, time: String, date: String) {
        // Find the correct cell and update it
        val timeSlots = listOf("8:00 AM", "9:30 AM", "11:00 AM", "12:30 PM", "1:30 PM", "3:00 PM")
        val timeIndex = timeSlots.indexOf(time)
        val dayIndex = currentWeek.dates.indexOf(date)

        if (timeIndex >= 0 && dayIndex >= 0) {
            val timeRow = binding.timeTableGrid.getChildAt(timeIndex + 1) as? LinearLayout
            val cell = timeRow?.getChildAt(dayIndex + 1) as? TimeSlotCell
            cell?.setEvent(event)
        }
    }

    private fun setupListeners() {
        binding.saveButton.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Save Timetable")
                .setMessage("All changes will be saved. Continue?")
                .setPositiveButton("Save") { _, _ ->
                    Toast.makeText(requireContext(), "Timetable saved", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()

    private fun createHeaderCell(text: String): TextView {
        return TextView(requireContext()).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextAppearance(androidx.appcompat.R.style.TextAppearance_AppCompat_Subhead)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            layoutParams = LinearLayout.LayoutParams(
                120.dpToPx(),
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(2.dpToPx(), 2.dpToPx(), 2.dpToPx(), 2.dpToPx())
            }
            background = ContextCompat.getDrawable(
                requireContext(),
                R.drawable.table_header_bg
            )
        }
    }

    private fun createTimeCell(time: String): TextView {
        return TextView(requireContext()).apply {
            this.text = time
            gravity = Gravity.CENTER or Gravity.END
            setTextAppearance(androidx.appcompat.R.style.TextAppearance_AppCompat_Small)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.iphone_text_black))
            setPadding(0, 0, 8.dpToPx(), 0)
            layoutParams = LinearLayout.LayoutParams(
                80.dpToPx(),
                60.dpToPx()
            ).apply {
                setMargins(2.dpToPx(), 2.dpToPx(), 2.dpToPx(), 2.dpToPx())
            }
            background = ContextCompat.getDrawable(requireContext(), R.drawable.iphone_time_cell_bg)
        }
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}*/
