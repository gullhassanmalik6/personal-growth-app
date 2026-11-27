package com.ghm.personalgrowth.Fragment

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentFitnessOverviewBinding
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModel
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FitnessOverviewFragment : Fragment() {

    private var _binding: FragmentFitnessOverviewBinding? = null
    private val binding get() = _binding!!
    private lateinit var waterViewModel: WaterIntakeViewModel
    private var loggedCalories: Int = 0
    private var activeMinutes: Int = 0
    private var workoutDone: Boolean = false
    private var currentSteps: Int = 0
    private var stepsUsable: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFitnessOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = requireActivity().application as MyApp
        waterViewModel = ViewModelProvider(
            this,
            WaterIntakeViewModelFactory(app.fitnessDatabase)
        )[WaterIntakeViewModel::class.java]
        val host = parentFragment as? FitnessModuleHost
        binding.setGoalButton.setOnClickListener { host?.editGoals() }
        binding.keepGoing.setOnClickListener { host?.openSection(FitnessDashboardFragment.SECTION_WORKOUTS) }
        binding.stepsCard.setOnClickListener { scrollToSteps() }
        binding.stepsTask.setOnClickListener { scrollToSteps() }
        binding.caloriesCard.setOnClickListener { host?.openSection(FitnessDashboardFragment.SECTION_NUTRITION) }
        binding.activeCard.setOnClickListener { host?.openSection(FitnessDashboardFragment.SECTION_WORKOUTS) }
        binding.waterCard.setOnClickListener { host?.openSection(FitnessDashboardFragment.SECTION_WATER) }
        binding.workoutTask.setOnClickListener { host?.openSection(FitnessDashboardFragment.SECTION_WORKOUTS) }
        binding.mealsTask.setOnClickListener { host?.openSection(FitnessDashboardFragment.SECTION_NUTRITION) }
        binding.waterTask.setOnClickListener { host?.openSection(FitnessDashboardFragment.SECTION_WATER) }
        binding.viewAllFitness.setOnClickListener { host?.openPlan() }
        waterViewModel.todayTotal.observe(viewLifecycleOwner) { refresh() }
        waterViewModel.goal.observe(viewLifecycleOwner) { refresh() }
        setupSteps(app)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        updateStepsAvailability()
        loadLoggedActivity()
    }

    private fun setupSteps(app: MyApp) {
        updateStepsAvailability()
        if (!app.stepCounterHelper.isStepCounterAvailable()) return
        app.stepCounterHelper.stepCount.observe(viewLifecycleOwner) { steps ->
            currentSteps = steps ?: 0
            refresh()
        }
    }

    private fun updateStepsAvailability() {
        val app = requireActivity().application as MyApp
        val helper = app.stepCounterHelper
        stepsUsable = helper.isStepCounterAvailable() && hasActivityRecognitionPermission()
        if (!helper.isStepCounterAvailable()) {
            binding.stepsCard.visibility = View.GONE
            binding.stepsTask.visibility = View.GONE
        } else {
            binding.stepsCard.visibility = View.VISIBLE
            binding.stepsTask.visibility = View.VISIBLE
        }
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun refresh() {
        if (_binding == null) return
        val prefs = requireContext().getSharedPreferences(
            FitnessDashboardFragment.PREFS,
            Context.MODE_PRIVATE
        )
        val stepGoal = prefs.getInt(
            FitnessDashboardFragment.STEP_GOAL,
            FitnessDashboardFragment.DEFAULT_STEP_GOAL
        )
        val calorieGoal = prefs.getInt(
            FitnessDashboardFragment.CALORIE_GOAL,
            FitnessDashboardFragment.DEFAULT_CALORIE_GOAL
        )
        val activeGoal = prefs.getInt(
            FitnessDashboardFragment.ACTIVE_GOAL,
            FitnessDashboardFragment.DEFAULT_ACTIVE_GOAL
        )
        val steps = if (stepsUsable) currentSteps else 0
        val calories = loggedCalories
        val active = activeMinutes
        val shownWater = waterViewModel.todayTotal.value ?: 0.0
        val shownWaterGoal = waterViewModel.goal.value ?: 0.0

        if (!stepsUsable) {
            val label = if ((requireActivity().application as MyApp).stepCounterHelper.isStepCounterAvailable()) {
                getString(R.string.steps_permission_needed)
            } else {
                getString(R.string.steps_unavailable)
            }
            binding.ringSteps.text = "—"
            binding.ringGoal.text = label
            binding.stepsRing.setProgressCompat(0, false)
            binding.stepsValue.text = label
            binding.stepsGoalLabel.text = getString(R.string.fitness_goal_line, formatNumber(stepGoal))
            binding.stepsBar.progress = 0
            binding.weekBubble.text = label
            binding.breakdownSteps.text = "—"
            binding.stepsStatus.text = label
        } else {
            binding.ringSteps.text = formatNumber(steps)
            binding.ringGoal.text = getString(R.string.fitness_step_goal, formatNumber(stepGoal))
            binding.stepsRing.setProgressCompat(percent(steps, stepGoal), false)
            binding.stepsValue.text = formatNumber(steps)
            binding.stepsGoalLabel.text = getString(R.string.fitness_goal_line, formatNumber(stepGoal))
            binding.stepsBar.progress = percent(steps, stepGoal)
            binding.weekBubble.text = getString(R.string.fitness_steps_bubble, formatNumber(steps))
            binding.breakdownSteps.text = formatNumber(steps)
            binding.stepsStatus.text = getString(
                R.string.fitness_steps_status,
                formatNumber(steps),
                formatNumber(stepGoal)
            )
        }

        binding.caloriesValue.text = formatNumber(calories)
        binding.caloriesGoalLabel.text = getString(R.string.fitness_goal_line, formatNumber(calorieGoal))
        binding.caloriesBar.progress = percent(calories, calorieGoal)

        binding.activeValue.text = getString(R.string.fitness_minutes, active)
        binding.activeGoalLabel.text = getString(R.string.fitness_minutes_goal, activeGoal)
        binding.activeBar.progress = percent(active, activeGoal)

        binding.waterValue.text = getString(R.string.fitness_liters, liters(shownWater))
        binding.waterGoalLabel.text = getString(R.string.fitness_liters_goal, liters(shownWaterGoal))
        binding.waterBar.progress = percent(shownWater.toInt(), shownWaterGoal.toInt().coerceAtLeast(1))
        binding.waterStatus.text = getString(
            R.string.fitness_water_status,
            liters(shownWater),
            liters(shownWaterGoal)
        )
        binding.workoutStatus.setText(
            if (workoutDone) R.string.fitness_completed else R.string.fitness_start
        )
    }

    private fun loadLoggedActivity() {
        val database = (requireActivity().application as MyApp).fitnessDatabase
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        viewLifecycleOwner.lifecycleScope.launch {
            val calories = withContext(Dispatchers.IO) {
                database.fitnessDao().getTotalCaloriesForDate(today) ?: 0.0
            }
            val workouts = withContext(Dispatchers.IO) {
                database.fitnessDao().getAllWorkouts(30)
            }
            loggedCalories = calories.toInt()
            val todayWorkouts = workouts.filter { it.dateString == today }
            workoutDone = todayWorkouts.isNotEmpty()
            activeMinutes = todayWorkouts.sumOf { it.durationMinutes }
            refresh()
        }
    }

    private fun scrollToSteps() {
        binding.overviewScroll.smoothScrollTo(0, binding.weeklyCard.top)
    }

    private fun percent(value: Int, goal: Int): Int {
        if (goal <= 0) return 0
        return ((value * 100f) / goal).toInt().coerceIn(0, 100)
    }

    private fun formatNumber(value: Int): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(value)
    }

    private fun liters(ml: Double): String {
        val liters = ml / 1000.0
        val pattern = if (liters % 1.0 == 0.0) "%.1f" else "%.1f"
        return String.format(Locale.US, pattern, liters)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
