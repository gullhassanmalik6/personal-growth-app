package com.ghm.personalgrowth.Fragment

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Activities.MainActivity
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentMainhomeBinding
import com.ghm.personalgrowth.utils.AvatarLoader
import com.ghm.personalgrowth.viewmodel.TaskViewModel
import com.ghm.personalgrowth.viewmodel.TaskViewModelFactory
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModel
import com.ghm.personalgrowth.viewmodel.WaterIntakeViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainhomeFragment : Fragment() {

    private var _binding: FragmentMainhomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var taskViewModel: TaskViewModel
    private lateinit var waterViewModel: WaterIntakeViewModel
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private var focusAction: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainhomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = requireActivity().application as MyApp
        taskViewModel = ViewModelProvider(
            this,
            TaskViewModelFactory(app.taskDatabase)
        )[TaskViewModel::class.java]
        waterViewModel = ViewModelProvider(
            this,
            WaterIntakeViewModelFactory(app.fitnessDatabase)
        )[WaterIntakeViewModel::class.java]

        bindHeader()
        bindClicks()
        bindFocus()
        setupSteps(app)
        refreshReminderBadge()
        taskViewModel.tasks.observe(viewLifecycleOwner) { tasks ->
            val list = tasks.orEmpty()
            if (list.isEmpty()) {
                hidePlanRows()
                binding.planEmpty.visibility = View.VISIBLE
                showProgress(0)
            } else {
                binding.planEmpty.visibility = View.GONE
                bindPlan(list)
                val done = list.count { it.isCompleted }
                showProgress((done * 100) / list.size)
            }
            updateReminderBadge(list)
            bindFocus(list)
        }
        waterViewModel.todayTotal.observe(viewLifecycleOwner) { renderWater() }
        waterViewModel.goal.observe(viewLifecycleOwner) { renderWater() }
        hidePlanRows()
        showProgress(0)
        renderWater()
        taskViewModel.loadAllTasks()
        loadActiveChallenges()
    }

    override fun onResume() {
        super.onResume()
        refreshReminderBadge()
        renderStepsLabel()
        if (_binding != null) loadActiveChallenges()
    }

    private fun bindHeader() {
        val prefs = requireContext().getSharedPreferences(HomeFragment.PREFS, Context.MODE_PRIVATE)
        val name = prefs.getString("name", null)?.takeIf { it.isNotBlank() }
            ?: getString(R.string.home_default_name)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> R.string.home_good_morning
            hour < 17 -> R.string.home_good_afternoon
            else -> R.string.home_good_evening
        }
        binding.greetingText.setText(greeting)
        binding.userName.text = getString(R.string.home_name_wave, name)
        binding.progressDate.text =
            SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date())

        binding.avatarImage.outlineProvider = ViewOutlineProvider.BACKGROUND
        binding.avatarImage.clipToOutline = true
        binding.avatarImage.setPadding(0, 0, 0, 0)
        AvatarLoader.load(binding.avatarImage, prefs.getString("photo_path", null))
    }

    private fun bindClicks() {
        binding.avatarImage.setOnClickListener {
            findNavController().navigate(R.id.profileHubFragment)
        }
        binding.menuButton.setOnClickListener {
            (activity as? MainActivity)?.openDrawer()
        }
        binding.bellButton.setOnClickListener {
            findNavController().navigate(R.id.remindersFragment)
        }
        binding.viewAllPlan.setOnClickListener { openPlan(PlanHubFragment.SECTION_TASKS) }
        binding.focusActionButton.setOnClickListener { focusAction?.invoke() }
        binding.stepsRow.setOnClickListener {
            openFitness(FitnessDashboardFragment.SECTION_OVERVIEW)
        }
        binding.waterRow.setOnClickListener {
            openFitness(FitnessDashboardFragment.SECTION_WATER)
        }
        binding.agentTalkButton.setOnClickListener { openAgent() }
        binding.agentTypeCommand.setOnClickListener { openAgent() }
        binding.agentPlanWeek.setOnClickListener {
            openAgent(getString(R.string.agent_plan_week))
        }
        binding.agentAddTask.setOnClickListener {
            openAgent(getString(R.string.agent_add_task))
        }
        binding.agentManageHabits.setOnClickListener {
            openWellness(WellnessHubFragment.SECTION_HABITS)
        }
        binding.coachRow.setOnClickListener {
            findNavController().navigate(R.id.aiCoachFragment)
        }
        binding.homeChallengesSeeAll.setOnClickListener {
            openWellness(WellnessHubFragment.SECTION_CHALLENGES)
        }
    }

    private fun openAgent(prefill: String? = null) {
        val args = Bundle().apply {
            if (!prefill.isNullOrBlank()) putString(AiAgentFragment.ARG_PREFILL, prefill)
        }
        findNavController().navigate(R.id.aiAgentFragment, args)
    }

    private fun loadActiveChallenges() {
        val app = requireActivity().application as MyApp
        viewLifecycleOwner.lifecycleScope.launch {
            val summaries = withContext(Dispatchers.IO) {
                com.ghm.personalgrowth.challenges.ChallengeRepository(
                    app.fitnessDatabase.challengeDao(),
                    app.fitnessDatabase.fitnessDao(),
                    app.fitnessDatabase.waterIntakeDao()
                ).getActiveChallenges()
            }
            if (_binding == null) return@launch
            binding.homeChallengesList.removeAllViews()
            if (summaries.isEmpty()) {
                binding.homeChallengesEmpty.visibility = View.VISIBLE
                return@launch
            }
            binding.homeChallengesEmpty.visibility = View.GONE
            summaries.take(3).forEach { summary ->
                val row = TextView(requireContext()).apply {
                    text = "${summary.challenge.title} · Day ${summary.currentDay}/${summary.challenge.durationDays} · ${summary.progressPercent}%"
                    setTextColor(com.ghm.personalgrowth.ui.PgColors.navy)
                    textSize = 13f
                    setPadding(0, dp(6), 0, dp(6))
                    setOnClickListener {
                        findNavController().navigate(
                            R.id.activeChallengeFragment,
                            Bundle().apply { putLong("userChallengeId", summary.challenge.id) }
                        )
                    }
                }
                binding.homeChallengesList.addView(row)
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun bindFocus(tasks: List<Task> = emptyList()) {
        val prefs = requireContext().getSharedPreferences(HomeFragment.PREFS, Context.MODE_PRIVATE)
        val goals = prefs.getStringSet("goals", emptySet()).orEmpty()
        val incomplete = tasks.count { !it.isCompleted }
        when {
            incomplete > 0 -> {
                binding.focusTitle.text = getString(R.string.today_focus_tasks_title, incomplete)
                binding.focusBody.setText(R.string.today_focus_tasks_body)
                binding.focusActionButton.setText(R.string.today_focus_action_plan)
                focusAction = { openPlan(PlanHubFragment.SECTION_TASKS) }
            }
            goals.contains("better_sleep") -> {
                binding.focusTitle.setText(R.string.today_focus_sleep_title)
                binding.focusBody.setText(R.string.today_focus_sleep_body)
                binding.focusActionButton.setText(R.string.today_focus_action_sleep)
                focusAction = { openWellness(WellnessHubFragment.SECTION_SLEEP) }
            }
            goals.contains("lose_weight") || goals.contains("build_muscle") || goals.contains("improve_fitness") -> {
                binding.focusTitle.setText(R.string.today_focus_fitness_title)
                binding.focusBody.setText(R.string.today_focus_fitness_body)
                binding.focusActionButton.setText(R.string.today_focus_action_fitness)
                focusAction = { openFitness(FitnessDashboardFragment.SECTION_WORKOUTS) }
            }
            goals.contains("healthy_habits") -> {
                binding.focusTitle.setText(R.string.today_focus_habits_title)
                binding.focusBody.setText(R.string.today_focus_habits_body)
                binding.focusActionButton.setText(R.string.today_focus_action_habits)
                focusAction = { openWellness(WellnessHubFragment.SECTION_HABITS) }
            }
            else -> {
                binding.focusTitle.setText(R.string.today_focus_default)
                binding.focusBody.setText(R.string.today_focus_body_default)
                binding.focusActionButton.setText(R.string.today_focus_action)
                focusAction = { openPlan(PlanHubFragment.SECTION_TASKS) }
            }
        }
    }

    private fun setupSteps(app: MyApp) {
        val helper = app.stepCounterHelper
        if (!helper.isStepCounterAvailable()) {
            binding.stepsRow.visibility = View.GONE
            return
        }
        binding.stepsRow.visibility = View.VISIBLE
        helper.stepCount.observe(viewLifecycleOwner) { renderStepsLabel(it) }
        renderStepsLabel(helper.stepCount.value)
    }

    private fun renderStepsLabel(steps: Int? = null) {
        val current = _binding ?: return
        val app = requireActivity().application as MyApp
        if (!app.stepCounterHelper.isStepCounterAvailable()) {
            current.stepsRow.visibility = View.GONE
            return
        }
        current.stepsRow.visibility = View.VISIBLE
        if (!hasActivityRecognitionPermission()) {
            current.homeStepsValue.setText(R.string.steps_permission_needed)
            return
        }
        val value = steps ?: app.stepCounterHelper.stepCount.value ?: 0
        current.homeStepsValue.text = getString(
            R.string.home_steps_value_format,
            NumberFormat.getIntegerInstance(Locale.US).format(value)
        )
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun refreshReminderBadge() {
        val database = (requireActivity().application as MyApp).taskDatabase
        viewLifecycleOwner.lifecycleScope.launch {
            val now = System.currentTimeMillis()
            val count = withContext(Dispatchers.IO) {
                database.taskDao().getAllTasks().count { task ->
                    task.alertEnabled &&
                        !task.isCompleted &&
                        task.reminderTime != null &&
                        (task.reminderTime?.time ?: 0L) >= now
                }
            }
            _binding?.bellBadge?.visibility = if (count > 0) View.VISIBLE else View.GONE
        }
    }

    private fun updateReminderBadge(tasks: List<Task>) {
        val now = System.currentTimeMillis()
        val hasUpcoming = tasks.any { task ->
            task.alertEnabled &&
                !task.isCompleted &&
                task.reminderTime != null &&
                (task.reminderTime?.time ?: 0L) >= now
        }
        binding.bellBadge.visibility = if (hasUpcoming) View.VISIBLE else View.GONE
    }

    private fun bindPlan(tasks: List<Task>) {
        val rows = listOf(
            PlanRow(binding.planRow1, binding.planCheck1, binding.planTime1, binding.planTitle1, binding.planBody1),
            PlanRow(binding.planRow2, binding.planCheck2, binding.planTime2, binding.planTitle2, binding.planBody2),
            PlanRow(binding.planRow3, binding.planCheck3, binding.planTime3, binding.planTitle3, binding.planBody3),
            PlanRow(binding.planRow4, binding.planCheck4, binding.planTime4, binding.planTitle4, binding.planBody4)
        )
        val shown = tasks.take(4)
        rows.forEachIndexed { index, row ->
            val task = shown.getOrNull(index)
            if (task == null) {
                row.container.visibility = View.GONE
                return@forEachIndexed
            }
            row.container.visibility = View.VISIBLE
            row.time.text = task.startTime?.let { timeFormat.format(it) }.orEmpty()
            row.title.text = task.name
            row.body.text = task.description
            if (task.isCompleted) {
                row.check.setImageResource(R.drawable.ic_splash_check)
                row.check.setBackgroundResource(R.drawable.bg_home_check_on)
            } else {
                row.check.setImageDrawable(null)
                row.check.setBackgroundResource(R.drawable.bg_home_check_off)
            }
        }
    }

    private fun hidePlanRows() {
        listOf(binding.planRow1, binding.planRow2, binding.planRow3, binding.planRow4)
            .forEach { it.visibility = View.GONE }
    }

    private fun showProgress(percent: Int) {
        binding.dailyProgress.setProgressCompat(percent, true)
        binding.progressPercent.text = getString(R.string.home_progress_percent, percent)
    }

    private fun renderWater() {
        val total = waterViewModel.todayTotal.value ?: 0.0
        val goal = waterViewModel.goal.value ?: 0.0
        binding.waterValue.text = getString(
            R.string.home_water_value,
            formatLiters(total),
            formatLiters(goal)
        )
    }

    private fun formatLiters(ml: Double): String {
        val liters = ml / 1000.0
        val pattern = if (liters % 1.0 == 0.0) "%.0f" else "%.1f"
        return String.format(Locale.US, pattern, liters)
    }

    private fun openPlan(section: Int) {
        findNavController().navigate(
            R.id.planHubFragment,
            Bundle().apply { putInt(PlanHubFragment.ARG_SECTION, section) }
        )
    }

    private fun openFitness(section: Int) {
        findNavController().navigate(
            R.id.fitnessDashboardFragment,
            Bundle().apply { putInt(FitnessDashboardFragment.ARG_SECTION, section) }
        )
    }

    private fun openWellness(section: Int) {
        findNavController().navigate(
            R.id.wellnessHubFragment,
            Bundle().apply { putInt(WellnessHubFragment.ARG_SECTION, section) }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private data class PlanRow(
        val container: LinearLayout,
        val check: ImageView,
        val time: TextView,
        val title: TextView,
        val body: TextView
    )
}
