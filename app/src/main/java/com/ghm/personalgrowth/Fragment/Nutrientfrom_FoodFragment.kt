package com.ghm.personalgrowth.Fragment

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.FoodAdapter
import com.ghm.personalgrowth.BuildConfig
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.Repository.FoodRepository
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.databinding.FragmentNutrientfromFoodBinding
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory

class Nutrientfrom_FoodFragment : Fragment() {

    private var _binding: FragmentNutrientfromFoodBinding? = null
    private val binding get() = _binding!!
    private lateinit var foodAdapter: FoodAdapter
    private val foodRepository = FoodRepository()
    private val appId get() = BuildConfig.EDAMAM_APP_ID
    private val appKey get() = BuildConfig.EDAMAM_APP_KEY

    private lateinit var fitnessViewModel: FitnessViewModel
    private var currentMode = Mode.SEARCH

    private enum class Mode {
        SEARCH, MANUAL
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNutrientfromFoodBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val database = (requireActivity().application as MyApp).fitnessDatabase
        val factory = FitnessViewModelFactory(database)
        fitnessViewModel = ViewModelProvider(this, factory)[FitnessViewModel::class.java]

        setupRecyclerView()
        setupMealTypeSpinner()
        setupTabButtons()
        setupSearchSection()
        setupManualSection()
        applyEdamamAvailability()
    }

    private fun applyEdamamAvailability() {
        val available = ApiConfig.hasEdamamKeys()
        binding.edamamUnavailableBanner.visibility = if (available) View.GONE else View.VISIBLE
        binding.btnSearchFood.isEnabled = available
        binding.btnSearchFood.alpha = if (available) 1f else 0.45f
        binding.etSearchFood.isEnabled = available
        if (!available) {
            switchToMode(Mode.MANUAL)
        }
    }

    private fun setupRecyclerView() {
        foodAdapter = FoodAdapter(emptyList())
        binding.recyclerViewFood.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = foodAdapter
        }
    }

    private fun setupMealTypeSpinner() {
        val mealTypes = arrayOf("Breakfast", "Lunch", "Dinner", "Snack")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, mealTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerMealType.adapter = adapter
    }

    private fun setupTabButtons() {
        binding.btnTabSearch.setOnClickListener { switchToMode(Mode.SEARCH) }
        binding.btnTabManual.setOnClickListener { switchToMode(Mode.MANUAL) }
    }

    private fun switchToMode(mode: Mode) {
        currentMode = mode
        when (mode) {
            Mode.SEARCH -> {
                binding.sectionSearch.visibility = View.VISIBLE
                binding.sectionManual.visibility = View.GONE
                binding.btnTabSearch.apply {
                    setBackgroundResource(R.drawable.bg_fitness_tab_on)
                    setTextColor(Color.WHITE)
                }
                binding.btnTabManual.apply {
                    setBackgroundResource(0)
                    setTextColor(resources.getColor(R.color.pg_navy, null))
                }
            }
            Mode.MANUAL -> {
                binding.sectionSearch.visibility = View.GONE
                binding.sectionManual.visibility = View.VISIBLE
                binding.btnTabManual.apply {
                    setBackgroundResource(R.drawable.bg_fitness_tab_on)
                    setTextColor(Color.WHITE)
                }
                binding.btnTabSearch.apply {
                    setBackgroundResource(0)
                    setTextColor(resources.getColor(R.color.pg_navy, null))
                }
            }
        }
    }

    private fun setupSearchSection() {
        binding.btnSearchFood.setOnClickListener {
            val foodName = binding.etSearchFood.text.toString().trim()
            if (foodName.isNotEmpty()) {
                fetchFoodData(foodName)
            } else {
                Toast.makeText(requireContext(), "Please enter a food name", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupManualSection() {
        binding.btnAddManualEntry.setOnClickListener { addManualEntry() }
    }

    private fun addManualEntry() {
        val mealType = binding.spinnerMealType.selectedItem.toString()
        val foodName = binding.etManualFoodName.text.toString().trim()
        val servingSize = binding.etManualServingSize.text.toString().trim()
        val caloriesStr = binding.etManualCalories.text.toString().trim()
        val proteinStr = binding.etManualProtein.text.toString().trim()
        val carbsStr = binding.etManualCarbs.text.toString().trim()
        val fatStr = binding.etManualFat.text.toString().trim()

        if (foodName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter food name", Toast.LENGTH_SHORT).show()
            return
        }
        if (servingSize.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter serving size", Toast.LENGTH_SHORT).show()
            return
        }
        if (caloriesStr.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter calories", Toast.LENGTH_SHORT).show()
            return
        }

        val calories = caloriesStr.toDoubleOrNull() ?: 0.0
        val protein = proteinStr.toDoubleOrNull() ?: 0.0
        val carbs = carbsStr.toDoubleOrNull() ?: 0.0
        val fat = fatStr.toDoubleOrNull() ?: 0.0

        if (calories < 0 || protein < 0 || carbs < 0 || fat < 0) {
            Toast.makeText(requireContext(), "Please enter valid positive numbers", Toast.LENGTH_SHORT).show()
            return
        }

        fitnessViewModel.addNutritionEntry(
            mealType = mealType,
            foodName = "$foodName ($servingSize)",
            quantity = 1.0,
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat
        )

        Toast.makeText(requireContext(), "Added $foodName to $mealType log!", Toast.LENGTH_LONG).show()
        clearManualEntryFields()
    }

    private fun clearManualEntryFields() {
        binding.etManualFoodName.text?.clear()
        binding.etManualServingSize.text?.clear()
        binding.etManualCalories.text?.clear()
        binding.etManualProtein.text?.clear()
        binding.etManualCarbs.text?.clear()
        binding.etManualFat.text?.clear()
        binding.spinnerMealType.setSelection(0)
    }

    private fun fetchFoodData(foodName: String) {
        if (!ApiConfig.hasEdamamKeys()) {
            com.ghm.personalgrowth.utils.UiStateViews.showError(
                errorRoot = binding.nutritionErrorState.root,
                title = getString(R.string.edamam_keys_missing),
                body = getString(R.string.edamam_keys_missing_detail)
            )
            Toast.makeText(requireContext(), getString(R.string.edamam_keys_missing), Toast.LENGTH_LONG).show()
            return
        }
        com.ghm.personalgrowth.utils.UiStateViews.hideAll(
            emptyRoot = null,
            loadingRoot = null,
            errorRoot = binding.nutritionErrorState.root
        )
        foodRepository.getFoodData(foodName, appId, appKey) { response ->
            activity?.runOnUiThread {
                if (response != null && response.hints.isNotEmpty()) {
                    foodAdapter = FoodAdapter(response.hints)
                    binding.recyclerViewFood.adapter = foodAdapter
                    com.ghm.personalgrowth.utils.UiStateViews.hideAll(
                        emptyRoot = null,
                        loadingRoot = null,
                        errorRoot = binding.nutritionErrorState.root
                    )
                } else {
                    com.ghm.personalgrowth.utils.UiStateViews.showError(
                        errorRoot = binding.nutritionErrorState.root,
                        title = getString(R.string.state_empty_title),
                        body = getString(R.string.state_empty_body),
                        onRetry = { fetchFoodData(foodName) }
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
