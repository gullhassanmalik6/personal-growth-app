package com.ghm.personalgrowth.Fragment

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.animation.ObjectAnimator
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.observe
import androidx.navigation.Navigation
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.TabOverviewBinding
import com.ghm.personalgrowth.utils.StepCounterHelper
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class OverviewTabFragment : Fragment() {
    
    private var _binding: TabOverviewBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: FitnessViewModel
    private var stepCounterHelper: StepCounterHelper? = null
    private var isProfileLoaded = false
    private var isBmiCalculatorVisible = false
    
    // Permission launcher for Activity Recognition
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            initializeStepCounter()
        } else {
            Toast.makeText(
                requireContext(),
                "Step counter permission denied. Feature disabled.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val database = (requireActivity().application as MyApp).fitnessDatabase
        val factory = FitnessViewModelFactory(database)
        viewModel = ViewModelProvider(this, factory)[FitnessViewModel::class.java]
        
        setupBmiCalculator()
        setupClickListeners()
        observeViewModel()
        loadData()
        loadExistingProfile()
        checkStepCounterPermissionAndStart()
    }
    
    private fun checkStepCounterPermissionAndStart() {
        // Check if step counter is available
        val database = (requireActivity().application as MyApp).fitnessDatabase
        val helper = StepCounterHelper(requireContext(), database)
        
        if (!helper.isStepCounterAvailable()) {
            Toast.makeText(
                requireContext(),
                "Step counter not available on this device",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        // Check permission for Android Q (API 29) and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED -> {
                    initializeStepCounter()
                }
                shouldShowRequestPermissionRationale(Manifest.permission.ACTIVITY_RECOGNITION) -> {
                    // Show explanation
                    Toast.makeText(
                        requireContext(),
                        "Step counter needs activity recognition permission to track your steps",
                        Toast.LENGTH_LONG
                    ).show()
                    requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                }
            }
        } else {
            // No permission needed for older Android versions
            initializeStepCounter()
        }
    }
    
    private fun initializeStepCounter() {
        val database = (requireActivity().application as MyApp).fitnessDatabase
        stepCounterHelper = StepCounterHelper(requireContext(), database)
        
        // Observe step count updates
        stepCounterHelper?.stepCount?.observe(viewLifecycleOwner) { steps ->
            binding.tvTodaySteps.text = steps.toString()
        }
        
        // Start counting
        stepCounterHelper?.startCounting()
    }
    
    private fun setupClickListeners() {
        binding.btnQuickLogMeal.setOnClickListener {
            try {
                // Navigate from activity's NavHostFragment for nested fragments
                val navController = Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                navController.navigate(R.id.action_fitnessDashboardFragment_to_nutrientfrom_FoodFragment)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Navigation error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnQuickLogWorkout.setOnClickListener {
            // Open workout dialog
            showWorkoutDialog()
        }
        
        binding.btnQuickAIScanner.setOnClickListener {
            try {
                // Navigate from activity's NavHostFragment for nested fragments
                val navController = Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                navController.navigate(R.id.action_fitnessDashboardFragment_to_foodImageRecognitionFragment)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Navigation error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun setupBmiCalculator() {
        // Setup Gender dropdown
        val genderOptions = arrayOf("Male", "Female", "Other")
        val genderAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, genderOptions)
        binding.spinnerGender.setAdapter(genderAdapter)
        binding.spinnerGender.setText("Male", false)
        
        // Setup Activity Level dropdown
        val activityOptions = arrayOf("Sedentary", "Lightly active", "Moderately active", "Very active", "Super active")
        val activityAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, activityOptions)
        binding.spinnerActivityLevel.setAdapter(activityAdapter)
        binding.spinnerActivityLevel.setText("Sedentary", false)
        
        // Toggle BMI Calculator visibility
        binding.btnToggleBmiCalculator.setOnClickListener {
            isBmiCalculatorVisible = !isBmiCalculatorVisible
            binding.layoutBmiCalculator.visibility = if (isBmiCalculatorVisible) View.VISIBLE else View.GONE
            binding.btnToggleBmiCalculator.text = if (isBmiCalculatorVisible) "▼ Hide" else "⚙️ Calculate"
        }
        
        // Calculate BMI button
        binding.btnCalculateBmi.setOnClickListener {
            calculateBMIAndGetRecommendations()
        }
    }
    
    private fun loadExistingProfile() {
        viewModel.userProfile.observe(viewLifecycleOwner) { profile ->
            if (profile != null && !isProfileLoaded) {
                isProfileLoaded = true
                
                // Populate form fields
                binding.etAge.setText(profile.age.toString())
                binding.etHeightFeet.setText(profile.heightFeet.toString())
                binding.etHeightInches.setText(profile.heightInches.toString())
                binding.etWeight.setText(profile.weight.toString())
                
                // Set gender
                binding.spinnerGender.setText(profile.gender, false)
                
                // Set activity level
                binding.spinnerActivityLevel.setText(profile.activityLevel, false)
                
                // Load latest BMI from BMI records
                viewModel.loadBMIRecords()
            }
        }
        
        // Observe BMI history to get the latest BMI
        viewModel.bmiHistory.observe(viewLifecycleOwner) { bmiRecords ->
            if (bmiRecords.isNotEmpty()) {
                val latestBmi = bmiRecords.first() // Already sorted by date DESC
                binding.tvBmiValue.text = String.format("%.1f", latestBmi.bmiValue)
                animateBMIGauge(latestBmi.bmiValue)
                
                // Set BMI category
                val (category, color) = when {
                    latestBmi.bmiValue < 18.5 -> "Underweight" to "#FF9800"
                    latestBmi.bmiValue < 25.0 -> "Normal" to "#4CAF50"
                    latestBmi.bmiValue < 30.0 -> "Overweight" to "#FF9800"
                    else -> "Obese" to "#F44336"
                }
                binding.tvBmiCategory.text = category
                binding.tvBmiCategory.setTextColor(android.graphics.Color.parseColor(color))
            }
        }
        
        // Also observe BMI updates
        viewModel.bmiValue.observe(viewLifecycleOwner) { bmi ->
            if (bmi > 0) {
                binding.tvBmiValue.text = String.format("%.1f", bmi)
                animateBMIGauge(bmi)
            }
        }
        
        viewModel.bmiCategory.observe(viewLifecycleOwner) { category ->
            if (category.isNotEmpty()) {
                binding.tvBmiCategory.text = category
                val color = when {
                    category.contains("Underweight", ignoreCase = true) -> "#FF9800"
                    category.contains("Normal", ignoreCase = true) -> "#4CAF50"
                    category.contains("Overweight", ignoreCase = true) -> "#FF9800"
                    else -> "#F44336"
                }
                binding.tvBmiCategory.setTextColor(android.graphics.Color.parseColor(color))
            }
        }
        
        viewModel.bmiRecommendation.observe(viewLifecycleOwner) { recommendation ->
            if (recommendation.isNotEmpty()) {
                binding.tvBmiRecommendation.text = recommendation
                binding.tvBmiRecommendation.visibility = View.VISIBLE
            }
        }
    }
    
    private fun calculateBMIAndGetRecommendations() {
        val ageText = binding.etAge.text.toString()
        val feetText = binding.etHeightFeet.text.toString()
        val inchesText = binding.etHeightInches.text.toString()
        val weightText = binding.etWeight.text.toString()
        
        if (ageText.isEmpty() || feetText.isEmpty() || inchesText.isEmpty() || weightText.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter all required details", Toast.LENGTH_SHORT).show()
            return
        }
        
        val age = ageText.toIntOrNull() ?: 0
        val gender = binding.spinnerGender.text.toString()
        val activityLevel = binding.spinnerActivityLevel.text.toString()
        val feet = feetText.toIntOrNull() ?: 0
        val inches = inchesText.toIntOrNull() ?: 0
        val weight = weightText.toDoubleOrNull() ?: 0.0
        
        if (age <= 0 || feet <= 0 || weight <= 0) {
            Toast.makeText(requireContext(), "Please enter valid values", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading
        binding.btnCalculateBmi.text = "Calculating..."
        binding.btnCalculateBmi.isEnabled = false
        
        viewModel.calculateAndSaveBMI(age, gender, feet, inches, weight, activityLevel)
        
        Toast.makeText(requireContext(), "BMI calculated with AI recommendations! 💪", Toast.LENGTH_SHORT).show()
        
        binding.btnCalculateBmi.text = "Calculate BMI with AI"
        binding.btnCalculateBmi.isEnabled = true
        
        // Auto-collapse calculator after calculation
        isBmiCalculatorVisible = false
        binding.layoutBmiCalculator.visibility = View.GONE
        binding.btnToggleBmiCalculator.text = "⚙️ Calculate"
    }
    
    private fun animateBMIGauge(bmi: Double) {
        val progress = when {
            bmi < 18.5 -> ((bmi / 40) * 25).toInt() // Underweight section
            bmi < 25 -> (25 + ((bmi - 18.5) / 6.5) * 40).toInt() // Normal section
            bmi < 30 -> (65 + ((bmi - 25) / 5) * 20).toInt() // Overweight section
            else -> (85 + ((bmi - 30) / 10) * 15).toInt() // Obese section
        }.coerceIn(0, 100)
        
        ObjectAnimator.ofInt(binding.progressBmi, "progress", 0, progress)
            .setDuration(1000)
            .start()
    }
    
    private fun observeViewModel() {
        // Calories
        viewModel.totalCalories.observe(viewLifecycleOwner) { total ->
            binding.tvTodayCalories.text = total.toInt().toString()
        }
        
        // BMI
        viewModel.bmiValue.observe(viewLifecycleOwner) { bmi ->
            if (bmi > 0) {
                binding.tvBmiValue.text = String.format("%.1f", bmi)
                val progress = ((bmi / 40.0) * 100).toInt().coerceIn(0, 100)
                binding.progressBmi.progress = progress
            }
        }
        
        viewModel.bmiCategory.observe(viewLifecycleOwner) { category ->
            binding.tvBmiCategory.text = category
            binding.tvBmiCategory.setTextColor(
                when (category) {
                    "Normal" -> resources.getColor(android.R.color.holo_green_dark, null)
                    "Overweight" -> resources.getColor(android.R.color.holo_orange_dark, null)
                    else -> resources.getColor(android.R.color.holo_red_dark, null)
                }
            )
        }
    }
    
    private fun loadData() {
        // Load today's data
        viewModel.loadTodaysNutrition()
        
        // Load water intake
        loadTodayWaterIntake()
        
        // Steps will be updated by StepCounterHelper observer
        // Load sleep
        loadTodaySleep()
        
        // Set a motivational tip
        binding.tvDailyTip.text = getRandomTip()
    }
    
    private fun loadTodayWaterIntake() {
        lifecycleScope.launch {
            try {
                val waterDatabase = (requireActivity().application as MyApp).waterIntakeDatabase
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val today = dateFormat.format(Date())
                
                val todayIntakes = waterDatabase.waterIntakeDao().getWaterIntakeByDate(today)
                val totalWater = todayIntakes.sumOf { it.amount }
                
                binding.tvTodayWater.text = "${totalWater.toInt()}ml"
            } catch (e: Exception) {
                e.printStackTrace()
                binding.tvTodayWater.text = "0ml"
            }
        }
    }
    
    private fun loadTodaySleep() {
        lifecycleScope.launch {
            try {
                val fitnessDatabase = (requireActivity().application as MyApp).fitnessDatabase
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val yesterday = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                val dateString = dateFormat.format(yesterday.time)
                
                val sleepRecord = fitnessDatabase.fitnessDao().getSleepByDate(dateString)
                if (sleepRecord != null) {
                    val hours = sleepRecord.sleepHours.toInt()
                    val minutes = ((sleepRecord.sleepHours - hours) * 60).toInt()
                    binding.tvTodaySleep.text = "${hours}h ${minutes}m"
                } else {
                    binding.tvTodaySleep.text = "0h"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                binding.tvTodaySleep.text = "0h"
            }
        }
    }
    
    private fun showWorkoutDialog() {
        val dialog = WorkoutDialogFragment()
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
                // Workout is already saved by the dialog to database
                Toast.makeText(
                    requireContext(),
                    "Workout logged successfully! 💪",
                    Toast.LENGTH_SHORT
                ).show()
                
                // Refresh the overview data
                loadData()
            }
        })
        dialog.show(childFragmentManager, "WorkoutDialog")
    }
    
    private fun getRandomTip(): String {
        val tips = listOf(
            "Stay hydrated! Aim for 8 glasses of water today.",
            "Small progress is still progress. Keep going! 💪",
            "Sleep is crucial for recovery. Aim for 7-9 hours.",
            "Don't skip meals. Consistent nutrition fuels your goals.",
            "Consistency beats perfection. Track your progress daily!",
            "Take the stairs today - every step counts!",
            "Meal prep on Sundays makes healthy eating easier.",
            "Listen to your body. Rest when you need it."
        )
        return tips.random()
    }
    
    override fun onResume() {
        super.onResume()
        stepCounterHelper?.startCounting()
    }
    
    override fun onPause() {
        super.onPause()
        stepCounterHelper?.stopCounting()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        stepCounterHelper?.stopCounting()
        stepCounterHelper = null
        _binding = null
    }
}

