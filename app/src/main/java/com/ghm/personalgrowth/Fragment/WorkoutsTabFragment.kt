package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.WorkoutLogAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Workout
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.TabWorkoutsBinding
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class WorkoutsTabFragment : Fragment() {

    private var _binding: TabWorkoutsBinding? = null
    private val binding get() = _binding!!
    private lateinit var fitnessViewModel: FitnessViewModel
    private lateinit var workoutAdapter: WorkoutLogAdapter
    private var section = SECTION_WORKOUTS
    private var workouts: List<Workout> = emptyList()
    private var currentSteps: Int = 0
    private var todayCalories: Int = 0
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabWorkoutsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.startWorkoutButton.setOnClickListener { openLogger() }
        binding.calendarButton.visibility = View.GONE
        binding.categoryStrength.setOnClickListener {
            openLogger(type = "Strength Training", name = getString(R.string.workouts_strength))
        }
        binding.categoryHiit.setOnClickListener {
            openLogger(type = "Cardio", name = getString(R.string.workouts_hiit), minutes = 20)
        }
        binding.categoryCardio.setOnClickListener {
            openLogger(type = "Cardio", name = getString(R.string.workouts_cardio), minutes = 25)
        }
        binding.categoryYoga.setOnClickListener {
            openLogger(type = "Flexibility", name = getString(R.string.workouts_yoga), minutes = 15)
        }
        simplifyWorkoutsUi()
        workoutAdapter = WorkoutLogAdapter { confirmDelete(it) }
        binding.loggedList.layoutManager = LinearLayoutManager(requireContext())
        binding.loggedList.adapter = workoutAdapter
        val app = requireActivity().application as MyApp
        fitnessViewModel = ViewModelProvider(
            this,
            FitnessViewModelFactory(app.fitnessDatabase)
        )[FitnessViewModel::class.java]
        fitnessViewModel.workouts.observe(viewLifecycleOwner) { loaded ->
            workouts = loaded.orEmpty()
            if (_binding == null) return@observe
            bindWeek(workouts)
            bindStats(workouts, todayCalories)
            bindLogged(workouts)
        }
        fitnessViewModel.todayLoggedCalories.observe(viewLifecycleOwner) { calories ->
            todayCalories = (calories ?: 0.0).toInt()
            if (_binding != null) bindStats(workouts, todayCalories)
        }
        if (app.stepCounterHelper.isStepCounterAvailable()) {
            app.stepCounterHelper.stepCount.observe(viewLifecycleOwner) { steps ->
                currentSteps = steps ?: 0
                if (_binding != null) bindStats(workouts, todayCalories)
            }
        }
        fitnessViewModel.loadWorkouts()
    }

    private fun simplifyWorkoutsUi() {
        binding.chipOverview.visibility = View.GONE
        binding.chipWorkouts.visibility = View.GONE
        binding.chipPrograms.visibility = View.GONE
        binding.chipExercises.visibility = View.GONE
        binding.recommendedSection.visibility = View.GONE
        binding.categoriesSeeAll.visibility = View.GONE
        binding.recommendedSeeAll.visibility = View.GONE
        binding.weeklySeeAll.visibility = View.GONE
        binding.weeklySection.visibility = View.VISIBLE
        binding.statsSection.visibility = View.VISIBLE
        binding.categoriesSection.visibility = View.VISIBLE
        binding.loggedSection.visibility = View.VISIBLE
        (binding.chipOverview.parent as? View)?.visibility = View.GONE
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::fitnessViewModel.isInitialized) {
            fitnessViewModel.loadWorkouts()
        }
    }

    private fun showSection(next: String) {
        section = next
        val chips = listOf(
            binding.chipOverview to SECTION_OVERVIEW,
            binding.chipWorkouts to SECTION_WORKOUTS,
            binding.chipPrograms to SECTION_PROGRAMS,
            binding.chipExercises to SECTION_EXERCISES
        )
        chips.forEach { (chip, key) ->
            val selected = key == next
            chip.setBackgroundResource(if (selected) R.drawable.bg_fitness_tab_on else 0)
            chip.setTextColor(if (selected) Color.WHITE else PgColors.navy)
        }
        binding.weeklySection.visibility = if (next == SECTION_PROGRAMS || next == SECTION_EXERCISES) View.GONE else View.VISIBLE
        binding.statsSection.visibility = if (next == SECTION_WORKOUTS || next == SECTION_OVERVIEW) View.VISIBLE else View.GONE
        binding.categoriesSection.visibility = if (next == SECTION_WORKOUTS || next == SECTION_PROGRAMS) View.VISIBLE else View.GONE
        binding.recommendedSection.visibility = if (next == SECTION_WORKOUTS || next == SECTION_EXERCISES) View.VISIBLE else View.GONE
        binding.loggedSection.visibility = if (next == SECTION_OVERVIEW) View.VISIBLE else View.GONE
    }

    private fun bindWeek(loaded: List<Workout>) {
        val minutes = minutesThisWeek(loaded)
        binding.weekRow.removeAllViews()
        val labels = resources.getStringArray(R.array.workout_days)
        minutes.forEachIndexed { index, value ->
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                if (index > 0) params.marginStart = dp(4)
                layoutParams = params
                setBackgroundResource(R.drawable.bg_plan_day_off)
                setPadding(dp(2), dp(8), dp(2), dp(8))
            }
            val mark = TextView(requireContext()).apply {
                gravity = Gravity.CENTER
                textSize = 11f
                when {
                    value >= 30 -> {
                        text = "✓"
                        setTextColor(Color.WHITE)
                        setBackgroundResource(R.drawable.bg_home_check_on)
                        val size = dp(16)
                        layoutParams = LinearLayout.LayoutParams(size, size)
                    }
                    value > 0 -> {
                        text = "•"
                        setTextColor(PgColors.blue)
                        textSize = 16f
                        setTypeface(typeface, Typeface.BOLD)
                    }
                    else -> {
                        text = ""
                        setBackgroundResource(R.drawable.bg_home_check_off)
                        val size = dp(16)
                        layoutParams = LinearLayout.LayoutParams(size, size)
                    }
                }
            }
            val name = TextView(requireContext()).apply {
                text = labels[index]
                gravity = Gravity.CENTER
                textSize = 10f
                setTextColor(PgColors.muted)
            }
            val amount = TextView(requireContext()).apply {
                text = getString(R.string.workouts_minutes, value)
                gravity = Gravity.CENTER
                textSize = 11f
                setTextColor(PgColors.navy)
                setTypeface(typeface, Typeface.BOLD)
            }
            card.addView(name)
            card.addView(mark)
            card.addView(amount)
            binding.weekRow.addView(card)
        }
    }

    private fun bindStats(loaded: List<Workout>, calories: Int) {
        val prefs = requireContext().getSharedPreferences(FitnessDashboardFragment.PREFS, Context.MODE_PRIVATE)
        val stepGoal = prefs.getInt(FitnessDashboardFragment.STEP_GOAL, FitnessDashboardFragment.DEFAULT_STEP_GOAL)
        val calorieGoal = prefs.getInt(FitnessDashboardFragment.CALORIE_GOAL, FitnessDashboardFragment.DEFAULT_CALORIE_GOAL)
        val activeGoal = prefs.getInt(FitnessDashboardFragment.ACTIVE_GOAL, FitnessDashboardFragment.DEFAULT_ACTIVE_GOAL)
        val shownCalories = calories
        val todayKey = dayFormat.format(Date())
        val todayMinutes = loaded.filter { it.dateString == todayKey }.sumOf { it.durationMinutes }
        val shownActive = todayMinutes
        val weekCount = countThisWeek(loaded)
        val app = requireActivity().application as MyApp
        val stepsAvailable = app.stepCounterHelper.isStepCounterAvailable()
        val stepsAllowed = hasActivityRecognitionPermission()
        when {
            !stepsAvailable -> {
                binding.stepsValue.setText(R.string.steps_unavailable)
            }
            !stepsAllowed -> {
                binding.stepsValue.setText(R.string.steps_permission_needed)
            }
            else -> {
                binding.stepsValue.text = formatNumber(currentSteps)
            }
        }
        binding.stepsGoal.text = getString(R.string.fitness_goal_line, formatNumber(stepGoal))
        binding.caloriesValue.text = formatNumber(shownCalories)
        binding.caloriesGoal.text = getString(R.string.fitness_goal_line, formatNumber(calorieGoal))
        binding.activeValue.text = getString(R.string.fitness_minutes, shownActive)
        binding.activeGoal.text = getString(R.string.fitness_minutes_goal, activeGoal)
        binding.countValue.text = getString(R.string.workouts_count_value, weekCount)
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun bindLogged(loaded: List<Workout>) {
        if (loaded.isEmpty()) {
            binding.loggedList.visibility = View.GONE
            workoutAdapter.submitList(emptyList())
            com.ghm.personalgrowth.utils.UiStateViews.showEmpty(
                emptyRoot = binding.emptyWorkoutsInclude.root,
                title = getString(R.string.workouts_empty_title),
                body = getString(R.string.workouts_empty_body)
            )
            return
        }
        com.ghm.personalgrowth.utils.UiStateViews.hideAll(
            emptyRoot = binding.emptyWorkoutsInclude.root,
            loadingRoot = null,
            errorRoot = null
        )
        binding.loggedList.visibility = View.VISIBLE
        workoutAdapter.submitList(loaded.take(8))
    }

    private fun minutesThisWeek(loaded: List<Workout>): IntArray {
        val totals = IntArray(7)
        val start = startOfWeek()
        loaded.forEach { workout ->
            val day = parseDay(workout.dateString) ?: return@forEach
            val index = ((day.timeInMillis - start.timeInMillis) / DAY_MS).toInt()
            if (index in 0..6) totals[index] += workout.durationMinutes
        }
        return totals
    }

    private fun countThisWeek(loaded: List<Workout>): Int {
        val start = startOfWeek().timeInMillis
        val end = start + 7 * DAY_MS
        return loaded.count { workout ->
            val day = parseDay(workout.dateString)?.timeInMillis ?: return@count false
            day in start until end
        }
    }

    private fun startOfWeek(): Calendar {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val delta = if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            -6
        } else {
            Calendar.MONDAY - cal.get(Calendar.DAY_OF_WEEK)
        }
        cal.add(Calendar.DAY_OF_YEAR, delta)
        return cal
    }

    private fun parseDay(value: String): Calendar? {
        return try {
            val date = dayFormat.parse(value) ?: return null
            Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun openLogger(type: String? = null, name: String? = null, minutes: Int = 0) {
        val dialog = WorkoutDialogFragment.create(type, name, minutes)
        dialog.setOnWorkoutSavedListener(object : WorkoutDialogFragment.OnWorkoutSavedListener {
            override fun onWorkoutSaved(
                workoutType: String,
                exerciseName: String,
                duration: Int,
                sets: Int?,
                reps: Int?,
                distance: Double?,
                caloriesBurned: Int?,
                notes: String?
            ) {
                saveWorkout(workoutType, exerciseName, duration, sets, reps, distance, caloriesBurned, notes)
            }
        })
        dialog.show(parentFragmentManager, "WorkoutDialog")
    }

    private fun saveWorkout(
        workoutType: String,
        exerciseName: String,
        duration: Int,
        sets: Int?,
        reps: Int?,
        distance: Double?,
        caloriesBurned: Int?,
        notes: String?
    ) {
        fitnessViewModel.addWorkout(
            workoutType,
            exerciseName,
            duration,
            sets,
            reps,
            distance,
            caloriesBurned,
            notes
        )
        Toast.makeText(requireContext(), getString(R.string.workouts_saved), Toast.LENGTH_SHORT).show()
    }

    private fun confirmDelete(workout: Workout) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.workouts_delete_title)
            .setMessage(R.string.workouts_delete_body)
            .setPositiveButton(R.string.plan_delete) { _, _ ->
                fitnessViewModel.deleteWorkout(workout)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun formatNumber(value: Int): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(value)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val SECTION_OVERVIEW = "overview"
        private const val SECTION_WORKOUTS = "workouts"
        private const val SECTION_PROGRAMS = "programs"
        private const val SECTION_EXERCISES = "exercises"
        private const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
