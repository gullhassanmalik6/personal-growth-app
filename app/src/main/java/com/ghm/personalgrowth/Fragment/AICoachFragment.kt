package com.ghm.personalgrowth.Fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.databinding.FragmentAiCoachBinding
import com.ghm.personalgrowth.utils.AICoachHelper
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import kotlinx.coroutines.launch

class AICoachFragment : Fragment() {
    
    private var _binding: FragmentAiCoachBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: FitnessViewModel
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAiCoachBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val database = (requireActivity().application as MyApp).fitnessDatabase
        val factory = FitnessViewModelFactory(database)
        viewModel = ViewModelProvider(this, factory)[FitnessViewModel::class.java]
        
        setupClickListeners()
        if (!ApiConfig.hasOpenAiKey()) {
            binding.tvDailyMotivation.text = getString(R.string.ai_unavailable)
        } else {
            loadDailyMotivation()
        }
    }

    private fun ensureAiAvailable(): Boolean {
        if (ApiConfig.hasOpenAiKey()) return true
        Toast.makeText(requireContext(), getString(R.string.ai_unavailable), Toast.LENGTH_LONG).show()
        return false
    }
    
    private fun setupClickListeners() {
        binding.btnRefreshMotivation.setOnClickListener {
            if (ensureAiAvailable()) loadDailyMotivation()
        }
        
        binding.btnWorkoutRecommendations.setOnClickListener {
            if (ensureAiAvailable()) getWorkoutRecommendations()
        }
        
        binding.btnMealPlan.setOnClickListener {
            if (ensureAiAvailable()) getMealPlan()
        }
        
        binding.btnProgressAnalysis.setOnClickListener {
            if (ensureAiAvailable()) analyzeProgress()
        }
        
        binding.btnExerciseTips.setOnClickListener {
            if (ensureAiAvailable()) showExerciseTipDialog()
        }
    }
    
    private fun loadDailyMotivation() {
        binding.tvDailyMotivation.text = "Loading your personalized message..."
        
        lifecycleScope.launch {
            try {
                val motivation = AICoachHelper.getMotivationalCoaching(
                    daysTracked = 7, // TODO: Calculate from database
                    goalsAchieved = 3,
                    currentStreak = 5
                )
                binding.tvDailyMotivation.text = motivation
            } catch (e: Exception) {
                binding.tvDailyMotivation.text = "You're doing great! Keep up the amazing work! 💪"
            }
        }
    }
    
    private fun getWorkoutRecommendations() {
        val profile = viewModel.userProfile.value
        
        if (profile == null) {
            Toast.makeText(
                requireContext(),
                "Please complete your profile in the Fitness tracker first",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val recommendations = AICoachHelper.getWorkoutRecommendations(profile)
                showLoading(false)
                showRecommendationDialog("💪 Workout Plan", recommendations)
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun getMealPlan() {
        val profile = viewModel.userProfile.value
        
        if (profile == null || profile.dailyCalories == null) {
            Toast.makeText(
                requireContext(),
                "Please complete your profile and calculate BMI first",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val mealPlan = AICoachHelper.getMealPlanRecommendations(
                    userProfile = profile,
                    dailyCalorieTarget = profile.dailyCalories!!,
                    proteinTarget = profile.proteinTarget ?: 150.0,
                    carbsTarget = profile.carbsTarget ?: 250.0,
                    fatTarget = profile.fatTarget ?: 65.0
                )
                showLoading(false)
                showRecommendationDialog("🍽️ Meal Plan", mealPlan)
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun analyzeProgress() {
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                // Calculate averages from actual data
                val avgCalories = viewModel.totalCalories.value ?: 0.0
                val avgProtein = viewModel.totalProtein.value ?: 0.0
                
                val analysis = AICoachHelper.analyzeWeeklyProgress(
                    avgCalories = avgCalories,
                    avgProtein = avgProtein,
                    workoutDays = 3, // TODO: Calculate from database
                    avgSleep = 7.5,
                    weightChange = 0.0
                )
                showLoading(false)
                showRecommendationDialog("📊 Weekly Progress Analysis", analysis)
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun showExerciseTipDialog() {
        val input = EditText(requireContext()).apply {
            hint = "Exercise name (e.g., Deadlift, Squat)"
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("🏋️ Exercise Form Tips")
            .setMessage("Enter the exercise you want tips for:")
            .setView(input)
            .setPositiveButton("Get Tips") { _, _ ->
                val exerciseName = input.text.toString()
                if (exerciseName.isNotBlank()) {
                    getExerciseTips(exerciseName)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun getExerciseTips(exerciseName: String) {
        showLoading(true)
        
        lifecycleScope.launch {
            try {
                val tips = AICoachHelper.getExerciseTips(exerciseName)
                showLoading(false)
                showRecommendationDialog("🏋️ $exerciseName - Form Tips", tips)
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun showRecommendationDialog(title: String, content: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setMessage(content)
            .setPositiveButton("Got it!", null)
            .setNeutralButton("Copy") { _, _ ->
                copyToClipboard(content)
            }
            .show()
    }
    
    private fun copyToClipboard(text: String) {
        val clipboard = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE) 
            as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("AI Coach Recommendation", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(requireContext(), "Copied to clipboard!", Toast.LENGTH_SHORT).show()
    }
    
    private fun showLoading(show: Boolean) {
        binding.loadingLayout.visibility = if (show) View.VISIBLE else View.GONE
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

