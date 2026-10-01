package com.ghm.personalgrowth

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.databinding.DialogAddEventBinding
import com.ghm.personalgrowth.model.TimetableEvent
import com.ghm.personalgrowth.viewmodel.TimetableViewModel
import java.util.*

class AddEventDialogFragment(
    private val defaultTime: String = "",
    private val defaultDay: String = "",
    private val defaultRowIndex: Int = 0,
    private val existingEvent: TimetableEvent? = null
) : DialogFragment() {
    private val TAG = "AddEventDialog"
    private val daysOfWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    interface OnEventSavedListener {
        fun onEventSaved(event: TimetableEvent)
    }

    interface OnDeleteListener {
        fun onDelete()
    }

    private var eventSavedListener: OnEventSavedListener? = null
    private var deleteListener: OnDeleteListener? = null
    private var _binding: DialogAddEventBinding? = null
    private val binding get() = _binding!!

    fun setOnEventSavedListener(listener: OnEventSavedListener) {
        eventSavedListener = listener
    }

    fun setOnDeleteListener(listener: OnDeleteListener) {
        deleteListener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        Log.d(TAG, "onCreateView: Initializing dialog with defaultTime=$defaultTime, defaultDay=$defaultDay, defaultRowIndex=$defaultRowIndex, existingEvent=$existingEvent")
        _binding = DialogAddEventBinding.inflate(inflater, container, false)

        existingEvent?.let { event ->
            binding.eventTitle.setText(event.title)
            binding.startTimeButton.text = event.startTime
            binding.notificationsSwitch.isChecked = event.notificationsEnabled
            binding.deleteButton.visibility = View.VISIBLE
            binding.saveButton.text = "Update"
            Log.d(TAG, "Populated dialog with existing event: ${event.title}")
        } ?: run {
            binding.startTimeButton.text = defaultTime
            binding.deleteButton.visibility = View.GONE
            binding.saveButton.text = "Save"
            Log.d(TAG, "Initialized dialog for new event with default time: $defaultTime")
        }

        binding.startTimeButton.setOnClickListener {
            Log.d(TAG, "startTimeButton clicked")
            showTimePicker(binding.startTimeButton)
        }

        val colors = listOf(
            ContextCompat.getColor(requireContext(), R.color.iphone_highlight) to "Blue",
            Color.parseColor("#34C759") to "Green",
            Color.parseColor("#FF9500") to "Orange",
            Color.parseColor("#FF2D55") to "Pink",
            Color.parseColor("#5856D6") to "Purple",
            Color.parseColor("#FF3B30") to "Red",
            Color.parseColor("#00C4B4") to "Teal",
            Color.parseColor("#FFD700") to "Gold",
            Color.parseColor("#8B008B") to "Magenta",
            Color.parseColor("#4682B4") to "Steel Blue",
            Color.parseColor("#FF6347") to "Tomato",
            Color.parseColor("#20B2AA") to "Light Sea Green",
            Color.parseColor("#DAA520") to "Goldenrod",
            Color.parseColor("#9932CC") to "Dark Orchid",
            Color.parseColor("#00CED1") to "Dark Turquoise",
            Color.parseColor("#FF4500") to "Orange Red",
            Color.parseColor("#6A5ACD") to "Slate Blue",
            Color.parseColor("#228B22") to "Forest Green",
            Color.parseColor("#DC143C") to "Crimson",
            Color.parseColor("#4169E1") to "Royal Blue",
            Color.parseColor("#9ACD32") to "Yellow Green",
            Color.parseColor("#BA55D3") to "Medium Orchid",
            Color.parseColor("#FF69B4") to "Hot Pink",
            Color.parseColor("#20B2AA") to "Cyan",
            Color.parseColor("#FFDAB9") to "Peach Puff",
            Color.parseColor("#6B8E23") to "Olive Drab"
        )

        binding.colorSpinner.adapter = object : ArrayAdapter<String>(
            requireContext(),
            R.layout.spinner_color_item,
            colors.map { it.second }
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.spinner_color_item, parent, false)
                val colorIcon = view.findViewById<ImageView>(R.id.colorIcon)
                val colorName = view.findViewById<TextView>(R.id.colorName)
                colorIcon.setColorFilter(colors[position].first)
                colorName.text = colors[position].second
                colorName.setTextColor(Color.BLACK) // Ensure text is readable
                return view
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.spinner_color_item, parent, false)
                val colorIcon = view.findViewById<ImageView>(R.id.colorIcon)
                val colorName = view.findViewById<TextView>(R.id.colorName)
                colorIcon.setColorFilter(colors[position].first)
                colorName.text = colors[position].second
                colorName.setTextColor(Color.BLACK) // Ensure text is readable
                return view
            }
        }

        existingEvent?.let { event ->
            val colorIndex = colors.indexOfFirst { it.first == event.color }
            if (colorIndex >= 0) {
                binding.colorSpinner.setSelection(colorIndex)
                Log.d(TAG, "Set color spinner to index $colorIndex for color ${event.color}")
            } else {
                Log.w(TAG, "Color ${event.color} not found in colors list, defaulting to first color")
                binding.colorSpinner.setSelection(0)
            }
        }

        binding.saveButton.setOnClickListener {
            Log.d(TAG, "saveButton clicked")
            val title = binding.eventTitle.text.toString()
            val startTime = binding.startTimeButton.text.toString()
            val color = colors[binding.colorSpinner.selectedItemPosition].first
            val notifications = binding.notificationsSwitch.isChecked

            if (title.isBlank()) {
                Toast.makeText(requireContext(), "Please enter a task title", Toast.LENGTH_SHORT).show()
                Log.w(TAG, "Save failed: Title is blank")
                return@setOnClickListener
            }

            val event = TimetableEvent(
                id = existingEvent?.id ?: 0L,
                title = title,
                startTime = startTime,
                day = defaultDay,
                rowIndex = defaultRowIndex,
                color = color,
                notificationsEnabled = notifications
            )

            Log.d(TAG, "Saving event: $event")
            eventSavedListener?.onEventSaved(event)
            if (notifications) {
                scheduleNotification(event)
            }
            dismiss()
        }

        binding.deleteButton.setOnClickListener {
            Log.d(TAG, "deleteButton clicked")
            deleteListener?.onDelete()
            dismiss()
        }

        binding.cancelButton.setOnClickListener {
            Log.d(TAG, "cancelButton clicked")
            dismiss()
        }

        return binding.root
    }

    private fun showTimePicker(button: Button) {
        val timeText = button.text.toString()
        val isPM = timeText.contains("PM", ignoreCase = true)
        val timeParts = timeText.replace(" AM", "", ignoreCase = true).replace(" PM", "", ignoreCase = true).split(":")

        val initialHour = try {
            timeParts[0].toInt() + if (isPM && timeParts[0].toInt() != 12) 12 else if (!isPM && timeParts[0].toInt() == 12) 0 else 0
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing initial hour from $timeText", e)
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
        val initialMinute = try {
            timeParts[1].toInt()
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing initial minute from $timeText", e)
            Calendar.getInstance().get(Calendar.MINUTE)
        }

        Log.d(TAG, "showTimePicker: Showing for button ${button.id}, initial time: $initialHour:$initialMinute")
        TimePickerDialog(
            requireContext(),
            { _, hourOfDay, minute ->
                val hour12 = if (hourOfDay > 12) hourOfDay - 12 else if (hourOfDay == 0) 12 else hourOfDay
                val amPm = if (hourOfDay >= 12) "PM" else "AM"
                val formattedTime = String.format("%02d:%02d %s", hour12, minute, amPm)
                button.text = formattedTime
                Log.d(TAG, "Selected time for ${button.id}: $formattedTime")
            },
            initialHour,
            initialMinute,
            false
        ).show()
    }

    private fun scheduleNotification(event: TimetableEvent) {
        Log.d(TAG, "scheduleNotification: Scheduling for event ${event.title}")
        val context = requireContext()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("title", event.title)
            putExtra("id", event.id.toInt())
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            event.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeParts = event.startTime.replace(" AM", "", ignoreCase = true).replace(" PM", "", ignoreCase = true).split(":")
        val hour = try {
            timeParts[0].toInt() + if (event.startTime.contains("PM", ignoreCase = true) && timeParts[0].toInt() != 12) 12 else if (event.startTime.contains("AM", ignoreCase = true) && timeParts[0].toInt() == 12) 0 else 0
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing hour: ${event.startTime}", e)
            return
        }
        val minute = try {
            timeParts[1].toInt()
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing minute: ${event.startTime}", e)
            return
        }

        val dayIndex = daysOfWeek.indexOf(event.day)
        if (dayIndex == -1) {
            Log.e(TAG, "Invalid day: ${event.day}")
            return
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, dayIndex + 2)
            if (before(Calendar.getInstance())) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }

        try {
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY * 7,
                pendingIntent
            )
            Log.d(TAG, "Scheduled notification for ${event.title} at ${event.startTime} on ${event.day}, time: ${calendar.time}")

            // Schedule end notification using next task's start time
            val viewModel = ViewModelProvider(requireActivity()).get(TimetableViewModel::class.java)
            val eventsInDay = viewModel.events.value?.filter { it.day == event.day && it.rowIndex > event.rowIndex }?.sortedBy { it.rowIndex }
            val nextEvent = eventsInDay?.firstOrNull()
            nextEvent?.let {
                val endIntent = Intent(context, NotificationReceiver::class.java).apply {
                    putExtra("title", "${event.title} Ended")
                    putExtra("id", event.id.toInt() + 1000) // Unique ID for end notification
                }
                val endPendingIntent = PendingIntent.getBroadcast(
                    context,
                    event.id.toInt() + 1000,
                    endIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val endTimeParts = it.startTime.replace(" AM", "", ignoreCase = true).replace(" PM", "", ignoreCase = true).split(":")
                val endHour = try {
                    endTimeParts[0].toInt() + if (it.startTime.contains("PM", ignoreCase = true) && endTimeParts[0].toInt() != 12) 12 else if (it.startTime.contains("AM", ignoreCase = true) && endTimeParts[0].toInt() == 12) 0 else 0
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing end hour: ${it.startTime}", e)
                    return
                }
                val endMinute = try {
                    endTimeParts[1].toInt()
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing end minute: ${it.startTime}", e)
                    return
                }

                val endCalendar = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, endHour)
                    set(Calendar.MINUTE, endMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    set(Calendar.DAY_OF_WEEK, dayIndex + 2)
                    if (before(Calendar.getInstance())) {
                        add(Calendar.WEEK_OF_YEAR, 1)
                    }
                }

                alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    endCalendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY * 7,
                    endPendingIntent
                )
                Log.d(TAG, "Scheduled end notification for ${event.title} at ${it.startTime} on ${event.day}")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to schedule notification: Permission denied", e)
            Toast.makeText(context, "Notification permission required", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        Log.d(TAG, "onStart: Dialog displayed")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Log.d(TAG, "onDestroyView: Cleaning up")
        _binding = null
    }
}