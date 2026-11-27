package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.Navigation
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.MealLogAdapter
import com.ghm.personalgrowth.Database.DailyNutrition
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.UserProfile
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.TabNutritionBinding
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import java.text.NumberFormat
import java.util.Locale

class NutritionTabFragment : Fragment() {

    private var _binding: TabNutritionBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: FitnessViewModel
    private lateinit var mealAdapter: MealLogAdapter
    private var meals: List<DailyNutrition> = emptyList()
    private var profile: UserProfile? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabNutritionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val database = (requireActivity().application as MyApp).fitnessDatabase
        val factory = FitnessViewModelFactory(database)
        viewModel = ViewModelProvider(this, factory)[FitnessViewModel::class.java]

        binding.logMealButton.setOnClickListener { openLogger() }
        binding.addMealButton.setOnClickListener { openLogger() }
        binding.seeDetails.setOnClickListener { scrollTo(binding.bottomRow) }
        binding.calendarButton.setOnClickListener { scrollTo(binding.mealsSection) }
        mealAdapter = MealLogAdapter { meal -> confirmDelete(meal.id) }
        binding.mealList.layoutManager = LinearLayoutManager(requireContext())
        binding.mealList.adapter = mealAdapter

        viewModel.todayNutrition.observe(viewLifecycleOwner) {
            meals = it
            render()
        }
        viewModel.userProfile.observe(viewLifecycleOwner) {
            profile = it
            render()
        }
        viewModel.loadTodaysNutrition()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::viewModel.isInitialized) {
            viewModel.loadTodaysNutrition()
        }
    }

    private fun render() {
        val current = _binding ?: return
        val logged = meals.isNotEmpty()
        val calories = meals.sumOf { it.calories }.toInt()
        val protein = meals.sumOf { it.protein }.toInt()
        val carbs = meals.sumOf { it.carbs }.toInt()
        val fat = meals.sumOf { it.fat }.toInt()
        val calorieGoal = goal(profile?.dailyCalories, DEFAULT_CALORIES)
        val proteinGoal = goal(profile?.proteinTarget, DEFAULT_PROTEIN)
        val carbsGoal = goal(profile?.carbsTarget, DEFAULT_CARBS)
        val fatGoal = goal(profile?.fatTarget, DEFAULT_FAT)

        current.calorieValue.text = formatNumber(calories)
        current.calorieGoal.text = getString(R.string.nutrition_kcal_goal, formatNumber(calorieGoal))
        current.calorieRing.setProgress(
            if (calorieGoal == 0) 0f else calories.toFloat() / calorieGoal,
            PgColors.success,
            PgColors.soft
        )
        current.breakdownCalories.text = formatNumber(calories)

        bindMacro(current.proteinValue, current.proteinBar, current.proteinGoal, protein, proteinGoal)
        bindMacro(current.carbsValue, current.carbsBar, current.carbsGoal, carbs, carbsGoal)
        bindMacro(current.fatValue, current.fatBar, current.fatGoal, fat, fatGoal)

        val proteinKcal = protein * 4.0
        val carbsKcal = carbs * 4.0
        val fatKcal = fat * 9.0
        val macroKcal = proteinKcal + carbsKcal + fatKcal
        val proteinShare = share(proteinKcal, macroKcal)
        val carbsShare = share(carbsKcal, macroKcal)
        val fatShare = if (macroKcal <= 0.0) 0 else (100 - proteinShare - carbsShare).coerceAtLeast(0)
        current.proteinPercent.text = getString(R.string.nutrition_share, proteinShare)
        current.carbsPercent.text = getString(R.string.nutrition_share, carbsShare)
        current.fatPercent.text = getString(R.string.nutrition_share, fatShare)
        if (proteinShare + carbsShare + fatShare == 0) {
            current.breakdownRing.setProgress(0f, PgColors.success, PgColors.soft)
        } else {
            current.breakdownRing.setParts(
                listOf(
                    proteinShare.toFloat() to PgColors.success,
                    carbsShare.toFloat() to PgColors.amber,
                    fatShare.toFloat() to PgColors.purple
                )
            )
        }

        if (!logged) {
            current.insightProteinTitle.setText(R.string.empty_not_logged)
            current.insightProteinBody.setText(R.string.empty_not_logged)
            current.insightBalanceTitle.setText(R.string.empty_not_logged)
            current.insightBalanceBody.setText(R.string.empty_not_logged)
        } else {
            val proteinRatio = if (proteinGoal == 0) 0f else protein.toFloat() / proteinGoal
            if (proteinRatio >= 0.7f) {
                current.insightProteinTitle.setText(R.string.nutrition_protein_good)
                current.insightProteinBody.setText(R.string.nutrition_protein_good_body)
            } else {
                current.insightProteinTitle.setText(R.string.nutrition_protein_low)
                current.insightProteinBody.setText(R.string.nutrition_protein_low_body)
            }
            val calorieRatio = if (calorieGoal == 0) 0f else calories.toFloat() / calorieGoal
            if (calorieRatio in 0.85f..1.1f) {
                current.insightBalanceTitle.setText(R.string.nutrition_balance)
                current.insightBalanceBody.setText(R.string.nutrition_balance_body)
            } else {
                current.insightBalanceTitle.setText(R.string.nutrition_balance_off)
                current.insightBalanceBody.setText(R.string.nutrition_balance_off_body)
            }
        }

        bindMeals(logged)
    }

    private fun bindMacro(
        value: TextView,
        bar: android.widget.ProgressBar,
        goalLabel: TextView,
        amount: Int,
        goal: Int
    ) {
        value.text = getString(R.string.nutrition_grams, amount)
        goalLabel.text = getString(R.string.nutrition_grams_goal, goal)
        bar.max = goal.coerceAtLeast(1)
        bar.progress = amount.coerceAtLeast(0)
    }

    private fun bindMeals(logged: Boolean) {
        if (!logged) {
            mealAdapter.submitList(emptyList())
            return
        }
        mealAdapter.submitList(meals.sortedBy { it.timestamp.time })
    }

    private fun openLogger() {
        val labels = arrayOf(getString(R.string.nutrition_scan), getString(R.string.nutrition_enter))
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.nutrition_title)
            .setItems(labels) { _, which ->
                if (which == 0 && !com.ghm.personalgrowth.config.ApiConfig.hasOpenAiKey()) {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.food_scan_unavailable),
                        Toast.LENGTH_LONG
                    ).show()
                    try {
                        Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                            .navigate(R.id.action_fitnessDashboardFragment_to_nutrientfrom_FoodFragment)
                    } catch (error: Exception) {
                        Toast.makeText(requireContext(), error.message, Toast.LENGTH_SHORT).show()
                    }
                    return@setItems
                }
                val action = if (which == 0) {
                    R.id.action_fitnessDashboardFragment_to_foodImageRecognitionFragment
                } else {
                    R.id.action_fitnessDashboardFragment_to_nutrientfrom_FoodFragment
                }
                try {
                    Navigation.findNavController(requireActivity(), R.id.nav_host_fragment).navigate(action)
                } catch (error: Exception) {
                    Toast.makeText(requireContext(), error.message, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun confirmDelete(id: Long) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.nutrition_delete_title)
            .setMessage(R.string.nutrition_delete_body)
            .setPositiveButton(R.string.plan_delete) { _, _ ->
                viewModel.deleteNutritionEntry(id)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun scrollTo(target: View) {
        binding.nutritionScroll.smoothScrollTo(0, target.top)
    }

    private fun goal(value: Double?, fallback: Int): Int {
        val number = value?.toInt() ?: 0
        return if (number > 0) number else fallback
    }

    private fun share(part: Double, total: Double): Int {
        if (total <= 0.0) return 0
        return (part / total * 100).toInt().coerceIn(0, 100)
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
        private const val DEFAULT_CALORIES = 2000
        private const val DEFAULT_PROTEIN = 120
        private const val DEFAULT_CARBS = 250
        private const val DEFAULT_FAT = 70
    }
}
