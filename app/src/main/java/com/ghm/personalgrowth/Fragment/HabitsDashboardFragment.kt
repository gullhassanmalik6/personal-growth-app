package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentHabitsDashboardBinding
import com.ghm.personalgrowth.utils.WellnessRoomStore
import com.ghm.personalgrowth.viewmodel.WellnessViewModel
import com.ghm.personalgrowth.viewmodel.WellnessViewModelFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class HabitsDashboardFragment : Fragment() {

    private var _binding: FragmentHabitsDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var wellnessViewModel: WellnessViewModel
    private var cachedHabits: List<HabitLine> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHabitsDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = parentFragment as? WellnessModuleHost
        val embedded = host != null
        binding.backButton.visibility = if (embedded) View.GONE else View.VISIBLE
        binding.chipSleep.visibility = if (embedded) View.GONE else View.VISIBLE
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.chipSleep.setOnClickListener {
            host?.openSection(WellnessHubFragment.SECTION_SLEEP)
                ?: findNavController().navigate(R.id.sleepDashboardFragment)
        }
        binding.buildButton.setOnClickListener { showAddHabit() }
        binding.addButton.setOnClickListener { showAddHabit() }
        binding.calendarButton.setOnClickListener { scrollTo(binding.weeklySection) }
        binding.weeklySeeAll.setOnClickListener { scrollTo(binding.weeklySection) }
        val app = requireActivity().application as MyApp
        wellnessViewModel = ViewModelProvider(
            this,
            WellnessViewModelFactory(requireActivity().application, app.fitnessDatabase)
        )[WellnessViewModel::class.java]
        wellnessViewModel.habits.observe(viewLifecycleOwner) { lines ->
            cachedHabits = lines.orEmpty().map {
                HabitLine(it.name, it.detail, it.time, it.category, it.done, it.progress)
            }
            if (_binding != null) render()
        }
        wellnessViewModel.refreshHabits()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::wellnessViewModel.isInitialized) {
            wellnessViewModel.refreshHabits()
        }
    }

    private fun render() {
        val current = _binding ?: return
        val habits = loadHabits()
        val done = habits.count { it.done }
        val total = habits.size
        val percent = if (total == 0) 0 else done * 100 / total
        val streak = prefs().getInt(KEY_STREAK, 0)

        current.doneValue.text = getString(R.string.habits_count, done, habits.size)
        current.doneRing.setProgress(
            if (total == 0) 0f else done / total.toFloat(),
            PgColors.success,
            PgColors.soft
        )
        current.streakValue.text = streak.toString()
        current.totalValue.text = habits.size.toString()
        current.weekPercent.text = getString(R.string.habits_percent, percent)
        current.streakDays.text = getString(R.string.habits_streak_days, streak)
        current.streakHint.setText(if (streak > 0) R.string.habits_keep else R.string.habits_start_streak)
        current.todayTitle.text = getString(R.string.habits_today, done, habits.size)
        if (habits.isEmpty()) {
            current.insightTitle.setText(R.string.empty_not_logged)
            current.insightBody.setText(R.string.empty_not_logged)
        } else if (percent >= 80) {
            current.insightTitle.setText(R.string.habits_insight_title)
            current.insightBody.text = getString(R.string.habits_insight_body, percent)
        } else {
            current.insightTitle.setText(R.string.habits_insight_low)
            current.insightBody.setText(R.string.habits_insight_low_body)
        }
        bindWeek(percent)
        bindStreakDots(done == habits.size && habits.isNotEmpty())
        bindHabits(habits)
    }

    private fun bindWeek(todayPercent: Int) {
        binding.weekBars.removeAllViews()
        binding.weekDays.removeAllViews()
        val values = IntArray(7)
        val today = todayIndex()
        values[today] = todayPercent
        val labels = resources.getStringArray(R.array.workout_days)
        values.forEachIndexed { index, value ->
            val column = LinearLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                orientation = LinearLayout.VERTICAL
            }
            column.addView(TextView(requireContext()).apply {
                text = "$value%"
                gravity = Gravity.CENTER
                setTextColor(if (value >= 100) PgColors.purpleDark else PgColors.muted)
                textSize = 8f
            })
            val height = (dp(70) * (value / 100f)).toInt().coerceAtLeast(dp(8))
            val color = if (value >= 100) PgColors.purpleDark else PgColors.purpleMuted
            column.addView(View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(12), height).apply { topMargin = dp(2) }
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_water_bar)
                backgroundTintList = ColorStateList.valueOf(color)
            })
            binding.weekBars.addView(column)
            binding.weekDays.addView(dayLabel(labels.getOrElse(index) { "" }))
        }
    }

    private fun bindStreakDots(todayComplete: Boolean) {
        binding.streakDots.removeAllViews()
        binding.streakDayLabels.removeAllViews()
        val labels = resources.getStringArray(R.array.workout_days)
        val today = todayIndex()
        labels.forEachIndexed { index, label ->
            val checked = index == today && todayComplete
            val holder = LinearLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                gravity = Gravity.CENTER
            }
            holder.addView(TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
                gravity = Gravity.CENTER
                text = if (checked) "✓" else ""
                setTextColor(PgColors.surface)
                textSize = 10f
                background = ContextCompat.getDrawable(
                    requireContext(),
                    if (checked) R.drawable.bg_home_check_on else R.drawable.bg_home_check_off
                )
            })
            binding.streakDots.addView(holder)
            binding.streakDayLabels.addView(dayLabel(label))
        }
    }

    private fun bindHabits(habits: List<HabitLine>) {
        val list = binding.habitList
        list.removeAllViews()
        if (habits.isEmpty()) {
            list.addView(TextView(requireContext()).apply {
                text = getString(R.string.empty_not_logged)
                setTextColor(PgColors.muted)
                setPadding(0, dp(8), 0, 0)
            })
            return
        }
        habits.forEachIndexed { index, habit ->
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val check = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
                gravity = Gravity.CENTER
                text = if (habit.done) "✓" else ""
                setTextColor(PgColors.surface)
                textSize = 12f
                background = ContextCompat.getDrawable(
                    requireContext(),
                    if (habit.done) R.drawable.bg_home_check_on else R.drawable.bg_home_check_off
                )
                setOnClickListener { toggleHabit(index) }
            }
            val icon = ImageView(requireContext()).apply {
                setImageResource(iconFor(habit))
                layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginStart = dp(8) }
            }
            val copy = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(8)
                }
            }
            copy.addView(TextView(requireContext()).apply {
                text = habit.name
                setTextColor(PgColors.navy)
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
            })
            copy.addView(TextView(requireContext()).apply {
                text = habit.detail
                setTextColor(PgColors.muted)
                textSize = 12f
            })
            val progress = TextView(requireContext()).apply {
                text = progressLabel(habit)
                setTextColor(if (habit.done) PgColors.successDark else PgColors.muted)
                textSize = 12f
            }
            val plus = TextView(requireContext()).apply {
                text = "+"
                gravity = Gravity.CENTER
                setTextColor(PgColors.blue)
                textSize = 18f
                setPadding(dp(10), 0, dp(6), 0)
                setOnClickListener { completeHabit(index) }
            }
            val more = ImageView(requireContext()).apply {
                setImageResource(R.drawable.ic_plan_dots)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
                setOnClickListener { confirmDelete(index) }
            }
            row.addView(check)
            row.addView(icon)
            row.addView(copy)
            row.addView(progress)
            row.addView(plus)
            row.addView(more)
            list.addView(row)
        }
    }

    private fun toggleHabit(index: Int) {
        val habits = loadHabits().toMutableList()
        val current = habits.getOrNull(index) ?: return
        val done = !current.done
        habits[index] = current.copy(
            done = done,
            progress = if (done) completedLabel(current) else ""
        )
        saveHabits(habits)
        noteStreak(habits.all { it.done })
        render()
    }

    private fun completeHabit(index: Int) {
        val habits = loadHabits().toMutableList()
        val current = habits.getOrNull(index) ?: return
        habits[index] = current.copy(done = true, progress = completedLabel(current))
        saveHabits(habits)
        noteStreak(habits.all { it.done })
        render()
    }

    private fun showAddHabit() {
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val name = EditText(requireContext()).apply { hint = getString(R.string.wellness_habit_name) }
        val detail = EditText(requireContext()).apply { hint = getString(R.string.wellness_habit_detail) }
        val time = EditText(requireContext()).apply { hint = getString(R.string.wellness_habit_time) }
        box.addView(name)
        box.addView(detail)
        box.addView(time)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.habits_build)
            .setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val title = name.text.toString().trim()
                if (title.isEmpty()) return@setPositiveButton
                val habits = loadHabits().toMutableList()
                habits.add(
                    HabitLine(
                        title,
                        detail.text.toString().trim().ifEmpty { getString(R.string.wellness_cat_wellness) },
                        time.text.toString().trim().ifEmpty { getString(R.string.wellness_water_time) },
                        getString(R.string.wellness_cat_wellness),
                        false,
                        ""
                    )
                )
                saveHabits(habits)
                render()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmDelete(index: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.wellness_delete_title)
            .setMessage(R.string.wellness_delete_body)
            .setPositiveButton(R.string.plan_delete) { _, _ ->
                val habits = loadHabits().toMutableList()
                if (index in habits.indices) habits.removeAt(index)
                saveHabits(habits)
                render()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun noteStreak(allDone: Boolean) {
        if (!allDone) return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val store = prefs()
        if (store.getString(KEY_STREAK_DAY, null) == today) return
        val next = store.getInt(KEY_STREAK, 0) + 1
        store.edit().putInt(KEY_STREAK, next).putString(KEY_STREAK_DAY, today).apply()
    }

    private fun loadHabits(): List<HabitLine> = cachedHabits

    private fun saveHabits(habits: List<HabitLine>) {
        cachedHabits = habits
        wellnessViewModel.saveHabits(
            habits.map {
                WellnessRoomStore.HabitLine(
                    id = 0L,
                    name = it.name,
                    detail = it.detail,
                    time = it.time,
                    category = it.category,
                    done = it.done,
                    progress = it.progress
                )
            }
        )
    }

    private fun progressLabel(habit: HabitLine): String {
        if (habit.progress.isNotBlank()) return habit.progress
        return if (habit.done) completedLabel(habit) else getString(R.string.habits_not_done)
    }

    private fun completedLabel(habit: HabitLine): String {
        val name = habit.name.lowercase()
        return when {
            "water" in name -> getString(R.string.habits_water_progress)
            "exercise" in name || "workout" in name -> getString(R.string.habits_exercise_progress)
            "book" in name || "read" in name -> getString(R.string.habits_book_progress)
            "meditat" in name -> getString(R.string.habits_meditation_progress)
            else -> getString(R.string.habits_done_label)
        }
    }

    private fun iconFor(habit: HabitLine): Int {
        val name = habit.name.lowercase()
        return when {
            "meditat" in name -> R.drawable.ic_interest_meditate
            "book" in name || "read" in name -> R.drawable.ic_interest_tasks
            "water" in name -> R.drawable.baseline_water_drop_24
            "exercise" in name || "workout" in name -> R.drawable.ic_onboarding_dumbbell
            "sleep" in name -> R.drawable.ic_onboarding_moon
            else -> R.drawable.ic_goal_target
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

    private fun todayIndex(): Int {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return (day + 5) % 7
    }

    private fun scrollTo(target: View) {
        val content = binding.habitsScroll.getChildAt(0)
        var y = 0
        var view: View? = target
        while (view != null && view != content) {
            y += view.top
            view = view.parent as? View
        }
        binding.habitsScroll.smoothScrollTo(0, y)
    }

    private fun prefs() = requireContext().getSharedPreferences(
        WellnessHubFragment.PREFS,
        android.content.Context.MODE_PRIVATE
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private data class HabitLine(
        val name: String,
        val detail: String,
        val time: String,
        val category: String,
        val done: Boolean,
        val progress: String
    )

    companion object {
        private const val KEY_STREAK = "habit_streak"
        private const val KEY_STREAK_DAY = "habit_streak_day"
    }
}
