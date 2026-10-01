package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.Navigation
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.MealLogAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.TabNutritionBinding
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory

class NutritionTabFragment : Fragment() {
    
    private var _binding: TabNutritionBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: FitnessViewModel
    private lateinit var mealAdapter: MealLogAdapter
    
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
        
        setupRecyclerView()
        setupClickListeners()
        observeViewModel()
        loadData()
    }
    
    private fun setupRecyclerView() {
        mealAdapter = MealLogAdapter { nutritionId ->
            viewModel.deleteNutritionEntry(nutritionId)
        }
        binding.rvMealLog.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = mealAdapter
        }
    }
    
    private fun setupClickListeners() {
        binding.btnAiFoodScanner.setOnClickListener {
            try {
                // Navigate from activity's NavHostFragment for nested fragments
                val navController = Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                navController.navigate(R.id.action_fitnessDashboardFragment_to_foodImageRecognitionFragment)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Navigation error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnManualEntry.setOnClickListener {
            try {
                // Navigate from activity's NavHostFragment for nested fragments
                val navController = Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                navController.navigate(R.id.action_fitnessDashboardFragment_to_nutrientfrom_FoodFragment)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Navigation error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun observeViewModel() {
        // Calories
        viewModel.totalCalories.observe(viewLifecycleOwner) { total ->
            val target = viewModel.userProfile.value?.dailyCalories ?: 2000.0
            binding.tvCaloriesProgress.text = "${total.toInt()} / ${target.toInt()} kcal"
        }
        
        viewModel.calorieProgress.observe(viewLifecycleOwner) { progress ->
            binding.progressCalories.progress = progress
        }
        
        // Macros
        viewModel.totalProtein.observe(viewLifecycleOwner) { total ->
            binding.tvProteinValue.text = "${total.toInt()}g"
        }
        
        viewModel.totalCarbs.observe(viewLifecycleOwner) { total ->
            binding.tvCarbsValue.text = "${total.toInt()}g"
        }
        
        viewModel.totalFat.observe(viewLifecycleOwner) { total ->
            binding.tvFatValue.text = "${total.toInt()}g"
        }
        
        // Meal log
        viewModel.todayNutrition.observe(viewLifecycleOwner) { meals ->
            if (meals.isNotEmpty()) {
                binding.rvMealLog.visibility = View.VISIBLE
                binding.tvNoMeals.visibility = View.GONE
                mealAdapter.submitList(meals)
            } else {
                binding.rvMealLog.visibility = View.GONE
                binding.tvNoMeals.visibility = View.VISIBLE
            }
        }
    }
    
    private fun loadData() {
        viewModel.loadTodaysNutrition()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

