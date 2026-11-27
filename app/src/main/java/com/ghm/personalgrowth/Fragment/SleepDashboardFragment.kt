package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.app.TimePickerDialog
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentSleepDashboardBinding
import com.ghm.personalgrowth.viewmodel.WellnessViewModel
import com.ghm.personalgrowth.viewmodel.WellnessViewModelFactory
import java.util.Calendar
import java.util.Locale

class SleepDashboardFragment : Fragment() {

    private var _binding: FragmentSleepDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var wellnessViewModel: WellnessViewModel
    private var section = SECTION_OVERVIEW
    private var cachedSleepMinutes = -1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSleepDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val embedded = parentFragment is WellnessHubFragment
        binding.backButton.visibility = if (embedded) View.GONE else View.VISIBLE
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.trackButton.setOnClickListener { showTrackDialog() }
        binding.goalCard.setOnClickListener { showGoalDialog() }
        binding.settingsGoalButton.setOnClickListener { showGoalDialog() }
        binding.setSchedule.setOnClickListener { showSchedule() }
        binding.chipOverview.setOnClickListener { showSection(SECTION_OVERVIEW) }
        binding.chipData.setOnClickListener { showSection(SECTION_DATA) }
        binding.chipSettings.setOnClickListener { showSection(SECTION_SETTINGS) }
        binding.weeklySeeAll.setOnClickListener { showSection(SECTION_DATA) }
        binding.calendarButton.setOnClickListener { scrollTo(binding.weeklySection) }
        val app = requireActivity().application as MyApp
        wellnessViewModel = ViewModelProvider(
            this,
            WellnessViewModelFactory(requireActivity().application, app.fitnessDatabase)
        )[WellnessViewModel::class.java]
        wellnessViewModel.todaySleepMinutes.observe(viewLifecycleOwner) { minutes ->
            cachedSleepMinutes = minutes ?: -1
            if (_binding != null) render()
        }
        wellnessViewModel.refreshSleep()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::wellnessViewModel.isInitialized) {
            wellnessViewModel.refreshSleep()
        }
    }

    private fun render() {
        val current = _binding ?: return
        val store = prefs()
        val saved = cachedSleepMinutes
        val logged = saved >= 0
        val minutes = if (logged) saved else 0
        val goal = store.getInt(KEY_GOAL, DEFAULT_GOAL).coerceAtLeast(60)
        val quality = if (!logged) 0 else ((minutes / goal.toFloat()) * 100).toInt().coerceIn(40, 100)
        val bed = store.getString(KEY_BED, DEFAULT_BED) ?: DEFAULT_BED
        val wake = store.getString(KEY_WAKE, DEFAULT_WAKE) ?: DEFAULT_WAKE

        current.durationValue.text = formatDuration(minutes)
        current.durationGoal.text = getString(R.string.sleep_of_goal, formatDuration(goal))
        current.durationBar.progress = ((minutes / goal.toFloat()) * 100).toInt().coerceIn(0, 100)
        current.goalValue.text = formatDuration(goal)
        if (logged) {
            current.qualityValue.text = getString(R.string.wellness_quality_value, quality)
            current.qualityLabel.setText(qualityWord(quality))
        } else {
            current.qualityValue.text = "—"
            current.qualityLabel.setText(R.string.empty_not_logged)
        }
        current.qualityBar.progress = quality
        current.stageTotal.text = formatDuration(minutes)
        current.bedValue.text = bed
        current.wakeValue.text = wake
        current.bedTarget.text = getString(R.string.sleep_target, bed)
        current.wakeTarget.text = getString(R.string.sleep_target, wake)

        val deep = if (logged) (minutes * 0.23f).toInt() else 0
        val rem = if (logged) (minutes * 0.19f).toInt() else 0
        val light = if (logged) (minutes - deep - rem).coerceAtLeast(0) else 0
        current.deepLine.text = stageLine(R.string.sleep_deep, deep, minutes)
        current.lightLine.text = stageLine(R.string.sleep_light, light, minutes)
        current.remLine.text = stageLine(R.string.sleep_rem, rem, minutes)
        current.stageRing.setParts(
            listOf(
                deep.toFloat() to PgColors.purpleDark,
                light.toFloat() to PgColors.purpleMuted,
                rem.toFloat() to PgColors.skyLight
            )
        )

        val today = todayIndex()
        val week = FloatArray(7)
        if (logged) week[today] = minutes / 60f
        bindWeek(week, today)
        val onTime = week.count { it >= 7f }
        if (!logged) {
            current.consistencyTitle.setText(R.string.empty_not_logged)
            current.consistencyBody.setText(R.string.empty_not_logged)
        } else {
            current.consistencyBody.text = getString(R.string.sleep_consistent_body, onTime)
            current.consistencyTitle.setText(
                if (onTime >= 5) R.string.sleep_consistent_great else R.string.sleep_quality_work
            )
        }
        bindConsistency(week)

        if (!logged) {
            current.insightDurationTitle.setText(R.string.empty_not_logged)
            current.insightDurationBody.setText(R.string.empty_not_logged)
            current.insightQualityTitle.setText(R.string.empty_not_logged)
            current.insightQualityBody.setText(R.string.empty_not_logged)
        } else if (minutes >= (goal * 0.9f).toInt()) {
            current.insightDurationTitle.setText(R.string.sleep_good_duration)
            current.insightDurationBody.setText(R.string.sleep_good_duration_body)
            if (quality >= 80) {
                current.insightQualityTitle.setText(R.string.sleep_better_quality)
                current.insightQualityBody.setText(R.string.sleep_better_quality_body)
            } else {
                current.insightQualityTitle.setText(R.string.sleep_quality_work)
                current.insightQualityBody.setText(R.string.sleep_quality_work_body)
            }
        } else {
            current.insightDurationTitle.setText(R.string.sleep_short_night)
            current.insightDurationBody.setText(R.string.sleep_short_night_body)
            if (quality >= 80) {
                current.insightQualityTitle.setText(R.string.sleep_better_quality)
                current.insightQualityBody.setText(R.string.sleep_better_quality_body)
            } else {
                current.insightQualityTitle.setText(R.string.sleep_quality_work)
                current.insightQualityBody.setText(R.string.sleep_quality_work_body)
            }
        }
        current.insightDeepBody.text = if (logged) {
            getString(R.string.sleep_deep_logged, formatDuration(deep))
        } else {
            getString(R.string.sleep_more_deep_body)
        }
        showSection(section)
    }

    private fun showSection(index: Int) {
        section = index
        val current = _binding ?: return
        styleChip(current.chipOverview, index == SECTION_OVERVIEW)
        styleChip(current.chipData, index == SECTION_DATA)
        styleChip(current.chipSettings, index == SECTION_SETTINGS)
        val overview = index == SECTION_OVERVIEW
        val data = index == SECTION_DATA
        val settings = index == SECTION_SETTINGS
        current.summarySection.visibility = if (overview || data || settings) View.VISIBLE else View.GONE
        current.chartsSection.visibility = if (overview || data) View.VISIBLE else View.GONE
        current.scheduleSection.visibility = if (overview || settings) View.VISIBLE else View.GONE
        current.consistencySection.visibility = if (overview || data) View.VISIBLE else View.GONE
        current.settingsSection.visibility = if (settings) View.VISIBLE else View.GONE
        current.insightsSection.visibility = if (overview || data) View.VISIBLE else View.GONE
        current.tipsSection.visibility = if (overview) View.VISIBLE else View.GONE
        if (settings) {
            current.scheduleRow.visibility = View.VISIBLE
            current.consistencySection.visibility = View.GONE
        } else if (data) {
            current.scheduleRow.visibility = View.VISIBLE
            current.scheduleSection.visibility = View.GONE
        } else {
            current.scheduleRow.visibility = View.VISIBLE
        }
    }

    private fun styleChip(chip: TextView, selected: Boolean) {
        chip.setBackgroundResource(if (selected) R.drawable.bg_wellness_button else 0)
        chip.setTextColor(if (selected) PgColors.surface else PgColors.navy)
    }

    private fun bindWeek(hours: FloatArray, today: Int) {
        binding.weekBars.removeAllViews()
        binding.weekDays.removeAllViews()
        val max = (hours.maxOrNull() ?: 8f).coerceAtLeast(8f)
        val labels = resources.getStringArray(R.array.workout_days)
        hours.forEachIndexed { index, value ->
            val column = LinearLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                orientation = LinearLayout.VERTICAL
            }
            if (index == today) {
                column.addView(TextView(requireContext()).apply {
                    text = formatDuration((value * 60).toInt())
                    setTextColor(PgColors.purpleDark)
                    textSize = 8f
                    gravity = Gravity.CENTER
                })
            }
            val barHeight = (dp(72) * (value / max)).toInt().coerceAtLeast(dp(8))
            val color = if (index == today) PgColors.purpleDark else PgColors.purpleMuted
            column.addView(View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(12), barHeight).apply { topMargin = dp(2) }
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_water_bar)
                backgroundTintList = ColorStateList.valueOf(color)
            })
            binding.weekBars.addView(column)
            binding.weekDays.addView(dayLabel(labels.getOrElse(index) { "" }))
        }
    }

    private fun bindConsistency(hours: FloatArray) {
        binding.consistencyRow.removeAllViews()
        binding.consistencyDays.removeAllViews()
        val labels = resources.getStringArray(R.array.workout_days)
        hours.forEachIndexed { index, value ->
            val holder = LinearLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                gravity = Gravity.CENTER
            }
            holder.addView(TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
                gravity = Gravity.CENTER
                text = if (value >= 7f) "✓" else ""
                setTextColor(PgColors.surface)
                textSize = 11f
                background = ContextCompat.getDrawable(
                    requireContext(),
                    if (value >= 7f) R.drawable.bg_home_check_on else R.drawable.bg_home_check_off
                )
            })
            binding.consistencyRow.addView(holder)
            binding.consistencyDays.addView(dayLabel(labels.getOrElse(index) { "" }))
        }
    }

    private fun dayLabel(label: String): TextView {
        return TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            gravity = Gravity.CENTER
            text = label
            setTextColor(PgColors.muted)
            textSize = 9f
        }
    }

    private fun showTrackDialog() {
        val store = prefs()
        val saved = cachedSleepMinutes
        val startMinutes = if (saved < 0) 420 else saved
        val label = TextView(requireContext()).apply { setPadding(dp(20), dp(12), dp(20), 0) }
        val bar = SeekBar(requireContext()).apply {
            max = 24
            progress = (startMinutes / 30).coerceIn(0, 24)
        }
        fun refresh() {
            label.text = getString(R.string.wellness_sleep_hours, bar.progress * 0.5f)
        }
        bar.setOnSeekBarChangeListener(simpleSeek { refresh() })
        refresh()
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), 0, dp(20), dp(8))
            addView(label)
            addView(bar)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.sleep_track)
            .setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val minutes = bar.progress * 30
                wellnessViewModel.saveSleep(
                    minutes,
                    store.getString(KEY_BED, DEFAULT_BED),
                    store.getString(KEY_WAKE, DEFAULT_WAKE)
                )
                cachedSleepMinutes = minutes
                render()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showGoalDialog() {
        val store = prefs()
        val goal = store.getInt(KEY_GOAL, DEFAULT_GOAL)
        val label = TextView(requireContext()).apply { setPadding(dp(20), dp(12), dp(20), 0) }
        val bar = SeekBar(requireContext()).apply {
            max = 8
            progress = (goal / 60 - 4).coerceIn(0, 8)
        }
        fun refresh() {
            label.text = formatDuration((bar.progress + 4) * 60)
        }
        bar.setOnSeekBarChangeListener(simpleSeek { refresh() })
        refresh()
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), 0, dp(20), dp(8))
            addView(label)
            addView(bar)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.sleep_goal_title)
            .setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                store.edit().putInt(KEY_GOAL, (bar.progress + 4) * 60).apply()
                render()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showSchedule() {
        val store = prefs()
        pickTime(23, 0) { bed ->
            store.edit().putString(KEY_BED, bed).apply()
            pickTime(6, 30) { wake ->
                store.edit().putString(KEY_WAKE, wake).apply()
                render()
            }
        }
    }

    private fun pickTime(hour: Int, minute: Int, onPicked: (String) -> Unit) {
        TimePickerDialog(requireContext(), { _, pickedHour, pickedMinute ->
            onPicked(formatClock(pickedHour, pickedMinute))
        }, hour, minute, false).show()
    }

    private fun stageLine(name: Int, minutes: Int, total: Int): String {
        val share = if (total <= 0) 0 else ((minutes * 100f) / total).toInt()
        val label = "${getString(name)}  ${formatDuration(minutes)}"
        return getString(R.string.sleep_stage_line, label, share)
    }

    private fun qualityWord(quality: Int): Int {
        return when {
            quality >= 80 -> R.string.sleep_quality_good
            quality >= 60 -> R.string.sleep_quality_fair
            else -> R.string.sleep_quality_low
        }
    }

    private fun formatDuration(minutes: Int): String {
        val hours = minutes / 60
        val rest = minutes % 60
        return if (rest == 0) "${hours}h" else "${hours}h ${rest}m"
    }

    private fun formatClock(hour: Int, minute: Int): String {
        val marker = if (hour >= 12) "PM" else "AM"
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, marker)
    }

    private fun todayIndex(): Int {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return (day + 5) % 7
    }

    private fun simpleSeek(onChange: () -> Unit): SeekBar.OnSeekBarChangeListener {
        return object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = onChange()
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
    }

    private fun scrollTo(target: View) {
        val content = binding.sleepScroll.getChildAt(0)
        var y = 0
        var view: View? = target
        while (view != null && view != content) {
            y += view.top
            view = view.parent as? View
        }
        binding.sleepScroll.smoothScrollTo(0, y)
    }

    private fun prefs() = requireContext().getSharedPreferences(WellnessHubFragment.PREFS, android.content.Context.MODE_PRIVATE)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val SECTION_OVERVIEW = 0
        private const val SECTION_DATA = 1
        private const val SECTION_SETTINGS = 2
        private const val KEY_GOAL = "sleep_goal"
        private const val KEY_BED = "bed_time"
        private const val KEY_WAKE = "wake_time"
        private const val DEFAULT_GOAL = 480
        private const val DEFAULT_BED = "11:00 PM"
        private const val DEFAULT_WAKE = "6:30 AM"
    }
}
