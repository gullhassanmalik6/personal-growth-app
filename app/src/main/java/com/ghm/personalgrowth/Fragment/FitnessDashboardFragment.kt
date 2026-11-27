package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import com.ghm.personalgrowth.Adaptors.FitnessTabAdapter
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentFitnessDashboardBinding

interface FitnessModuleHost {
    fun openSection(index: Int)
    fun editGoals()
    fun openPlan()
}

class FitnessDashboardFragment : Fragment(), FitnessModuleHost {

    private var _binding: FragmentFitnessDashboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFitnessDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.pager.adapter = FitnessTabAdapter(this)
        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                styleTabs(position)
            }
        })
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.settingsButton.setOnClickListener { editGoals() }
        binding.tabOverview.setOnClickListener { openSection(SECTION_OVERVIEW) }
        binding.tabWorkouts.setOnClickListener { openSection(SECTION_WORKOUTS) }
        binding.tabNutrition.setOnClickListener { openSection(SECTION_NUTRITION) }
        binding.tabWater.setOnClickListener { openSection(SECTION_WATER) }

        val section = arguments?.getInt(ARG_SECTION) ?: SECTION_OVERVIEW
        openSection(section)
    }

    override fun openSection(index: Int) {
        val safe = index.coerceIn(SECTION_OVERVIEW, SECTION_WATER)
        if (binding.pager.currentItem != safe) {
            binding.pager.setCurrentItem(safe, false)
        }
        styleTabs(safe)
    }

    override fun editGoals() {
        val prefs = requireContext().getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        val stepGoal = numberField(prefs.getInt(STEP_GOAL, DEFAULT_STEP_GOAL).toString())
        val calorieGoal = numberField(prefs.getInt(CALORIE_GOAL, DEFAULT_CALORIE_GOAL).toString())
        val activeGoal = numberField(prefs.getInt(ACTIVE_GOAL, DEFAULT_ACTIVE_GOAL).toString())
        val form = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
            addView(label(getString(R.string.fitness_goal_steps)))
            addView(stepGoal)
            addView(label(getString(R.string.fitness_goal_calories)))
            addView(calorieGoal)
            addView(label(getString(R.string.fitness_goal_active)))
            addView(activeGoal)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.fitness_goals)
            .setView(form)
            .setPositiveButton(R.string.fitness_save) { _, _ ->
                prefs.edit()
                    .putInt(STEP_GOAL, stepGoal.text.toString().toIntOrNull() ?: DEFAULT_STEP_GOAL)
                    .putInt(CALORIE_GOAL, calorieGoal.text.toString().toIntOrNull() ?: DEFAULT_CALORIE_GOAL)
                    .putInt(ACTIVE_GOAL, activeGoal.text.toString().toIntOrNull() ?: DEFAULT_ACTIVE_GOAL)
                    .apply()
                childFragmentManager.fragments.filterIsInstance<FitnessOverviewFragment>()
                    .forEach { it.refresh() }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun openPlan() {
        findNavController().navigate(R.id.planHubFragment)
    }

    private fun styleTabs(selected: Int) {
        val tabs = listOf(
            Tab(binding.tabOverview, binding.tabOverviewIcon, binding.tabOverviewLabel, PgColors.surface),
            Tab(binding.tabWorkouts, binding.tabWorkoutsIcon, binding.tabWorkoutsLabel, PgColors.indigo),
            Tab(binding.tabNutrition, binding.tabNutritionIcon, binding.tabNutritionLabel, PgColors.amber),
            Tab(binding.tabWater, binding.tabWaterIcon, binding.tabWaterLabel, PgColors.skyBright)
        )
        tabs.forEachIndexed { index, tab ->
            val on = index == selected
            tab.root.setBackgroundResource(if (on) R.drawable.bg_fitness_tab_on else 0)
            tab.label.setTextColor(if (on) Color.WHITE else PgColors.navy)
            tab.icon.setColorFilter(if (on) Color.WHITE else tab.accent)
        }
    }

    private fun label(text: String): TextView {
        return TextView(requireContext()).apply {
            this.text = text
            setTextColor(PgColors.text)
            textSize = 13f
            setPadding(0, 16, 0, 4)
        }
    }

    private fun numberField(value: String): EditText {
        return EditText(requireContext()).apply {
            setText(value)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setTextColor(PgColors.navy)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private data class Tab(
        val root: LinearLayout,
        val icon: ImageView,
        val label: TextView,
        val accent: Int
    )

    companion object {
        const val ARG_SECTION = "section"
        const val PREFS = "fitness_module"
        const val STEP_GOAL = "step_goal"
        const val CALORIE_GOAL = "calorie_goal"
        const val ACTIVE_GOAL = "active_goal"
        const val SECTION_OVERVIEW = 0
        const val SECTION_WORKOUTS = 1
        const val SECTION_NUTRITION = 2
        const val SECTION_WATER = 3
        const val DEFAULT_STEP_GOAL = 10000
        const val DEFAULT_CALORIE_GOAL = 500
        const val DEFAULT_ACTIVE_GOAL = 60
    }
}
