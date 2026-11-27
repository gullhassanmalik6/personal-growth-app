package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.app.TimePickerDialog
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.WaterIntake
import com.ghm.personalgrowth.Database.WaterIntakeDao
import com.ghm.personalgrowth.Database.WaterIntakeSettings
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.TabWaterBinding
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModel
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModelFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class WaterTabFragment : Fragment() {

    private var _binding: TabWaterBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: WaterIntakeViewModel
    private var total = 0.0
    private var goal = 2500.0
    private var entries: List<WaterIntake> = emptyList()
    private var history: List<WaterIntakeDao.WaterIntakeHistory> = emptyList()
    private var settings: WaterIntakeSettings? = null
    private var bindingReminders = false
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabWaterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val database = (requireActivity().application as MyApp).fitnessDatabase
        viewModel = ViewModelProvider(
            this,
            WaterIntakeViewModelFactory(database)
        )[WaterIntakeViewModel::class.java]

        binding.logWaterButton.setOnClickListener { showAmountChooser() }
        binding.add100.setOnClickListener { addAmount(100.0) }
        binding.add250.setOnClickListener { addAmount(250.0) }
        binding.add500.setOnClickListener { addAmount(500.0) }
        binding.add1000.setOnClickListener { addAmount(1000.0) }
        binding.goalEdit.setOnClickListener { showGoalDialog() }
        binding.calendarButton.setOnClickListener { scrollToLog() }
        binding.seeAll.setOnClickListener { showAllEntries() }
        binding.reminderEnabled.setOnCheckedChangeListener { _, checked ->
            if (bindingReminders) return@setOnCheckedChangeListener
            val current = settings ?: return@setOnCheckedChangeListener
            if (current.enabled != checked) {
                viewModel.updateSettings(current.copy(enabled = checked))
            }
        }
        binding.reminderStart.setOnClickListener { showReminderTime(start = true) }
        binding.reminderEnd.setOnClickListener { showReminderTime(start = false) }
        binding.reminderInterval.setOnClickListener { showIntervalDialog() }

        viewModel.todayTotal.observe(viewLifecycleOwner) {
            total = it ?: 0.0
            viewModel.loadHistory(7)
            render()
        }
        viewModel.goal.observe(viewLifecycleOwner) {
            goal = it ?: 2500.0
            render()
        }
        viewModel.todayWaterIntake.observe(viewLifecycleOwner) {
            entries = it
            render()
        }
        viewModel.history.observe(viewLifecycleOwner) {
            history = it
            render()
        }
        viewModel.settings.observe(viewLifecycleOwner) {
            settings = it
            renderReminders()
        }
        viewModel.loadTodayData()
        viewModel.loadHistory(7)
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::viewModel.isInitialized) {
            viewModel.loadTodayData()
            viewModel.loadHistory(7)
        }
    }

    private fun render() {
        val current = _binding ?: return
        val shownTotal = total
        val shownGoal = goal
        val divisor = if (shownGoal > 0.0) shownGoal else 1.0
        val percent = if (shownGoal <= 0.0) 0 else ((shownTotal / divisor) * 100).roundToInt().coerceAtLeast(0)
        val glasses = (shownTotal / GLASS_ML).roundToInt()
        val glassGoal = (shownGoal / GLASS_ML).roundToInt()
        val nothingLogged = shownTotal <= 0.0 && entries.isEmpty()

        current.progressAmount.text = getString(R.string.water_liters, shownTotal / 1000.0)
        current.progressGoal.text = getString(R.string.water_goal_line, shownGoal / 1000.0)
        current.progressPercent.text = getString(R.string.water_percent, percent)
        current.progressRing.setProgress(
            (shownTotal / divisor).toFloat(),
            PgColors.sky,
            PgColors.softBlueFill
        )
        current.glassesCount.text = glasses.toString()
        current.glassesOf.text = getString(R.string.water_glasses_of, glassGoal)
        current.glassesBar.max = glassGoal.coerceAtLeast(1)
        current.glassesBar.progress = glasses.coerceAtLeast(0)
        current.goalAmount.text = getString(R.string.water_liters, shownGoal / 1000.0)

        if (nothingLogged) {
            current.insightTrackTitle.setText(R.string.empty_not_logged)
            current.insightTrackBody.setText(R.string.empty_not_logged)
        } else if (percent >= 100) {
            current.insightTrackTitle.setText(R.string.water_done)
            current.insightTrackBody.setText(R.string.water_done_body)
        } else if (percent >= 70) {
            current.insightTrackTitle.setText(R.string.water_on_track)
            current.insightTrackBody.setText(R.string.water_on_track_body)
        } else {
            current.insightTrackTitle.setText(R.string.water_keep)
            current.insightTrackBody.setText(R.string.water_keep_body)
        }
        val left = (glassGoal - glasses).coerceAtLeast(0)
        if (nothingLogged) {
            current.insightNextTitle.setText(R.string.empty_not_logged)
            current.insightNextBody.setText(R.string.empty_not_logged)
        } else if (left == 0) {
            current.insightNextTitle.setText(R.string.water_next_done)
            current.insightNextBody.setText(R.string.water_done_body)
        } else {
            val title = if (left == 1) R.string.water_next else R.string.water_next_plural
            current.insightNextTitle.text = getString(title, left)
            current.insightNextBody.setText(R.string.water_next_body)
        }
        current.insightTimeBody.setText(
            if (entries.isEmpty()) R.string.empty_not_logged else bestTimeMessage()
        )

        bindLog()
        bindChart(shownGoal.toInt())
    }

    private fun renderReminders() {
        val current = settings ?: return
        bindingReminders = true
        binding.reminderEnabled.isChecked = current.enabled
        bindingReminders = false
        binding.reminderStart.text = getString(R.string.water_reminder_start) + "  " + formatClock(current.startTime)
        binding.reminderEnd.text = getString(R.string.water_reminder_end) + "  " + formatClock(current.endTime)
        val hours = (current.intervalMinutes / 60).coerceAtLeast(1)
        binding.reminderInterval.text = getString(R.string.water_reminder_every, hours)
        val next = viewModel.getNextReminderTime()
        binding.reminderNext.text = if (!current.enabled || next.isEmpty()) {
            getString(R.string.water_reminder_off)
        } else {
            getString(R.string.water_reminder_next, next)
        }
    }

    private fun showReminderTime(start: Boolean) {
        val current = settings ?: return
        val time = parseClock(if (start) current.startTime else current.endTime)
        TimePickerDialog(requireContext(), { _, hourOfDay, minute ->
            val value = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
            val updated = if (start) current.copy(startTime = value) else current.copy(endTime = value)
            viewModel.updateSettings(updated)
        }, time.first, time.second, false).show()
    }

    private fun showIntervalDialog() {
        val hours = arrayOf("1", "2", "3", "4")
        val labels = hours.map { getString(R.string.water_reminder_every, it.toInt()) }.toTypedArray()
        val current = settings?.intervalMinutes ?: 120
        val selected = when (current) {
            60 -> 0
            180 -> 2
            240 -> 3
            else -> 1
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.water_interval_title)
            .setSingleChoiceItems(labels, selected) { _, which ->
                val minutes = (which + 1) * 60
                settings?.let { viewModel.updateSettings(it.copy(intervalMinutes = minutes)) }
            }
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun formatClock(time: String): String {
        val (hour, minute) = parseClock(time)
        val suffix = if (hour >= 12) "PM" else "AM"
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
    }

    private fun parseClock(time: String): Pair<Int, Int> {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return hour to minute
    }

    private fun bindLog() {
        val list = binding.logList
        list.removeAllViews()
        val rows = loggedRows()
        if (rows.isEmpty()) {
            list.addView(TextView(requireContext()).apply {
                text = getString(R.string.empty_not_logged)
                setTextColor(PgColors.muted)
                textSize = 13f
                setPadding(0, dp(8), 0, 0)
            })
            return
        }
        rows.take(5).forEach { row -> addLogRow(list, row) }
    }

    private fun addLogRow(parent: LinearLayout, row: LogLine) {
        val line = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(7), 0, dp(7))
        }
        line.addView(TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = row.time
            setTextColor(PgColors.text)
            textSize = 12f
        })
        line.addView(TextView(requireContext()).apply {
            text = getString(R.string.water_ml, row.amount)
            setTextColor(PgColors.navy)
            textSize = 13f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        val more = ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_plan_dots)
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginStart = dp(6) }
            setOnClickListener {
                if (row.id == null) showAmountChooser() else confirmDelete(row.id)
            }
        }
        line.addView(more)
        parent.addView(line)
    }

    private fun bindChart(shownGoal: Int) {
        val values = weekValues()
        val peak = maxOf(shownGoal, values.maxOrNull() ?: 0)
        val scale = (peak * 1.15f).toInt().coerceAtLeast(1)
        val chartHeight = binding.weekBars.height.takeIf { it > 0 } ?: dp(110)
        binding.weekBars.removeAllViews()
        binding.weekDays.removeAllViews()
        val labels = resources.getStringArray(R.array.workout_days)
        values.forEachIndexed { index, amount ->
            val height = (chartHeight * (amount / scale.toFloat())).toInt().coerceAtLeast(if (amount > 0) dp(8) else dp(3))
            val ratio = amount / scale.toFloat()
            val color = when {
                ratio >= 0.85f -> PgColors.skyDark
                ratio >= 0.55f -> PgColors.sky
                else -> PgColors.skySoft
            }
            val bar = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, height, 1f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                }
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_water_bar)
                backgroundTintList = ColorStateList.valueOf(color)
            }
            binding.weekBars.addView(bar)
            binding.weekDays.addView(TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                gravity = Gravity.CENTER
                text = labels.getOrElse(index) { "" }
                setTextColor(PgColors.muted)
                textSize = 10f
            })
        }
        val lineY = chartHeight * (1f - shownGoal / scale.toFloat())
        binding.goalLine.translationY = lineY
        binding.goalLineLabel.translationY = (lineY - dp(14)).coerceAtLeast(0f)
        binding.goalLineLabel.text = getString(R.string.water_liters, shownGoal / 1000.0)
        if (binding.weekBars.height == 0) {
            binding.weekBars.post { if (_binding != null) bindChart(shownGoal) }
        }
    }

    private fun weekValues(): IntArray {
        val values = IntArray(7)
        val start = startOfWeek().timeInMillis
        history.forEach { day ->
            val index = indexFor(day.dateString, start) ?: return@forEach
            values[index] = (day.totalAmount ?: 0.0).toInt()
        }
        val todayIndex = indexFor(dayFormat.format(Date()), start)
        if (todayIndex != null) values[todayIndex] = entries.sumOf { it.amount }.toInt()
        return values
    }

    private fun indexFor(date: String, startMillis: Long): Int? {
        val parsed = dayFormat.parse(date) ?: return null
        val day = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diff = ((day.timeInMillis - startMillis) / DAY_MS).toInt()
        return diff.takeIf { it in 0..6 }
    }

    private fun startOfWeek(): Calendar {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val delta = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        calendar.add(Calendar.DAY_OF_YEAR, -delta)
        return calendar
    }

    private fun bestTimeMessage(): Int {
        val buckets = IntArray(3)
        entries.forEach { entry ->
            val hour = Calendar.getInstance().apply { time = entry.timestamp }.get(Calendar.HOUR_OF_DAY)
            val index = when (hour) {
                in 5..11 -> 0
                in 12..16 -> 1
                else -> 2
            }
            buckets[index] += entry.amount.toInt()
        }
        return when (buckets.indices.maxByOrNull { buckets[it] } ?: 1) {
            0 -> R.string.water_best_morning
            2 -> R.string.water_best_evening
            else -> R.string.water_best_afternoon
        }
    }

    private fun showAmountChooser() {
        val labels = arrayOf(
            getString(R.string.water_100),
            getString(R.string.water_250),
            getString(R.string.water_500),
            getString(R.string.water_1000),
            getString(R.string.water_custom)
        )
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.water_log_title)
            .setItems(labels) { _, which ->
                when (which) {
                    0 -> addAmount(100.0)
                    1 -> addAmount(250.0)
                    2 -> addAmount(500.0)
                    3 -> addAmount(1000.0)
                    else -> showCustomAmount()
                }
            }
            .show()
    }

    private fun showCustomAmount() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_custom_water_amount, null)
        val seekBar = dialogView.findViewById<SeekBar>(R.id.seekBarAmount)
        val amountLabel = dialogView.findViewById<TextView>(R.id.tvAmount)
        var selected = 250.0
        seekBar.max = 19
        seekBar.progress = 4
        amountLabel.text = getString(R.string.water_ml, selected.toInt())
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                selected = (progress + 1) * 50.0
                amountLabel.text = getString(R.string.water_ml, selected.toInt())
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.water_custom)
            .setView(dialogView)
            .setPositiveButton(android.R.string.ok) { _, _ -> addAmount(selected) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showGoalDialog() {
        val settings = viewModel.settings.value ?: return
        val dialogView = layoutInflater.inflate(R.layout.dialog_custom_water_amount, null)
        val seekBar = dialogView.findViewById<SeekBar>(R.id.seekBarAmount)
        val amountLabel = dialogView.findViewById<TextView>(R.id.tvAmount)
        var selected = settings.dailyGoal
        seekBar.max = 49
        seekBar.progress = ((selected / 100.0) - 1).toInt().coerceIn(0, 49)
        amountLabel.text = getString(R.string.water_liters, selected / 1000.0)
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                selected = (progress + 1) * 100.0
                amountLabel.text = getString(R.string.water_liters, selected / 1000.0)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.water_goal_title)
            .setView(dialogView)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                viewModel.updateSettings(settings.copy(dailyGoal = selected))
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showAllEntries() {
        val lines = loggedRows().map { "${it.time}    ${getString(R.string.water_ml, it.amount)}" }.toTypedArray()
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.water_log_title)
        if (lines.isEmpty()) {
            dialog.setMessage(R.string.empty_not_logged)
        } else {
            dialog.setItems(lines, null)
        }
        dialog.setPositiveButton(android.R.string.ok, null).show()
    }

    private fun confirmDelete(id: Long) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.water_delete_title)
            .setMessage(R.string.water_delete_body)
            .setPositiveButton(R.string.plan_delete) { _, _ -> viewModel.deleteWaterIntake(id) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun addAmount(amount: Double) {
        viewModel.addWaterIntake(amount)
        Toast.makeText(
            requireContext(),
            getString(R.string.water_added, getString(R.string.water_ml, amount.toInt())),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun loggedRows(): List<LogLine> {
        return entries.sortedBy { it.timestamp.time }.map {
            LogLine(timeFormat.format(it.timestamp), it.amount.toInt(), it.id)
        }
    }

    private fun scrollToLog() {
        binding.waterScroll.smoothScrollTo(0, binding.logSection.top)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private data class LogLine(val time: String, val amount: Int, val id: Long?)

    companion object {
        private const val GLASS_ML = 250.0
        private const val DAY_MS = 86_400_000L
    }
}
