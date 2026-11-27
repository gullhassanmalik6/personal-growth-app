package com.ghm.personalgrowth.Fragment

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.config.ApiConfig
import com.ghm.personalgrowth.databinding.FragmentFoodImageRecognitionBinding
import com.ghm.personalgrowth.model.FoodRecognitionResult
import com.ghm.personalgrowth.utils.FoodImageRecognitionHelper
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

class FoodImageRecognitionFragment : Fragment() {
    
    private var _binding: FragmentFoodImageRecognitionBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: FitnessViewModel
    
    private var currentImageBitmap: Bitmap? = null
    private var currentPhotoPath: String? = null
    private var recognitionResult: FoodRecognitionResult? = null
    
    // Camera launcher
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && currentPhotoPath != null) {
            loadImageFromPath(currentPhotoPath!!)
        }
    }
    
    // Gallery launcher
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { loadImageFromUri(it) }
    }
    
    // Permission launcher
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFoodImageRecognitionBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val database = (requireActivity().application as MyApp).fitnessDatabase
        val factory = FitnessViewModelFactory(database)
        viewModel = ViewModelProvider(this, factory)[FitnessViewModel::class.java]
        
        setupMealTypeSpinner()
        setupClickListeners()
        applyScanAvailability()
    }

    private fun applyScanAvailability() {
        val available = ApiConfig.hasOpenAiKey()
        binding.aiScanUnavailableBanner.visibility = if (available) View.GONE else View.VISIBLE
        val alpha = if (available) 1f else 0.45f
        listOf(binding.btnTakePhoto, binding.btnSelectFromGallery, binding.btnAnalyzeFood).forEach {
            it.isEnabled = available
            it.alpha = alpha
        }
    }
    
    private fun setupMealTypeSpinner() {
        val mealTypes = arrayOf("Breakfast", "Lunch", "Dinner", "Snack")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, mealTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerMealType.adapter = adapter
    }
    
    private fun setupClickListeners() {
        binding.btnTakePhoto.setOnClickListener {
            if (!ApiConfig.hasOpenAiKey()) {
                Toast.makeText(requireContext(), getString(R.string.food_scan_unavailable), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            checkCameraPermissionAndLaunch()
        }
        
        binding.btnSelectFromGallery.setOnClickListener {
            if (!ApiConfig.hasOpenAiKey()) {
                Toast.makeText(requireContext(), getString(R.string.food_scan_unavailable), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            pickImageLauncher.launch("image/*")
        }
        
        binding.btnAnalyzeFood.setOnClickListener {
            analyzeFood()
        }
        
        binding.btnAddToLog.setOnClickListener {
            addToNutritionLog()
        }
    }
    
    private fun checkCameraPermissionAndLaunch() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                launchCamera()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    
    private fun launchCamera() {
        try {
            val photoFile = createImageFile()
            currentPhotoPath = photoFile.absolutePath
            
            val photoUri: Uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                photoFile
            )
            
            takePictureLauncher.launch(photoUri)
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Error creating image file", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun createImageFile(): File {
        val storageDir = requireContext().cacheDir
        return File.createTempFile(
            "JPEG_${System.currentTimeMillis()}_",
            ".jpg",
            storageDir
        )
    }
    
    private fun loadImageFromPath(path: String) {
        try {
            val bitmap = BitmapFactory.decodeFile(path)
            currentImageBitmap = bitmap
            binding.ivFoodImage.setImageBitmap(bitmap)
            binding.btnAnalyzeFood.isEnabled = ApiConfig.hasOpenAiKey()
            hideResults()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Error loading image", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun loadImageFromUri(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            currentImageBitmap = bitmap
            binding.ivFoodImage.setImageBitmap(bitmap)
            binding.btnAnalyzeFood.isEnabled = ApiConfig.hasOpenAiKey()
            hideResults()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(requireContext(), "Error loading image", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun analyzeFood() {
        if (!ApiConfig.hasOpenAiKey()) {
            binding.aiScanUnavailableBanner.visibility = View.VISIBLE
            Toast.makeText(requireContext(), getString(R.string.food_scan_unavailable), Toast.LENGTH_LONG).show()
            return
        }
        val bitmap = currentImageBitmap ?: return
        
        binding.loadingLayout.visibility = View.VISIBLE
        binding.btnAnalyzeFood.isEnabled = false
        hideResults()
        
        lifecycleScope.launch {
            try {
                val base64Image = FoodImageRecognitionHelper.bitmapToBase64(bitmap)
                val result = FoodImageRecognitionHelper.recognizeFoodFromImage(base64Image)
                
                binding.loadingLayout.visibility = View.GONE
                binding.btnAnalyzeFood.isEnabled = true
                
                if (result != null) {
                    recognitionResult = result
                    displayResults(result)
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Failed to analyze food. Please try again.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                binding.loadingLayout.visibility = View.GONE
                binding.btnAnalyzeFood.isEnabled = true
                e.printStackTrace()
                Toast.makeText(
                    requireContext(),
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    
    private fun displayResults(result: FoodRecognitionResult) {
        binding.resultsCard.visibility = View.VISIBLE
        
        binding.tvFoodName.text = result.foodName
        binding.tvServingSize.text = result.servingSize
        binding.tvCalories.text = "${result.calories.toInt()} kcal"
        binding.tvProtein.text = "${result.protein.toInt()} g"
        binding.tvCarbs.text = "${result.carbs.toInt()} g"
        binding.tvFat.text = "${result.fat.toInt()} g"
        
        // Show confidence level
        when (result.confidence.lowercase()) {
            "high" -> Toast.makeText(requireContext(), "✅ High confidence recognition", Toast.LENGTH_SHORT).show()
            "medium" -> Toast.makeText(requireContext(), "⚠️ Medium confidence - verify values", Toast.LENGTH_SHORT).show()
            "low" -> Toast.makeText(requireContext(), "⚠️ Low confidence - please verify", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun hideResults() {
        binding.resultsCard.visibility = View.GONE
        recognitionResult = null
    }
    
    private fun addToNutritionLog() {
        val result = recognitionResult ?: return
        val mealType = binding.spinnerMealType.selectedItem.toString()
        
        viewModel.addNutritionEntry(
            mealType = mealType,
            foodName = result.foodName,
            quantity = 1.0, // Assuming 1 serving
            calories = result.calories,
            protein = result.protein,
            carbs = result.carbs,
            fat = result.fat
        )
        
        Toast.makeText(
            requireContext(),
            "✅ Added to nutrition log!",
            Toast.LENGTH_SHORT
        ).show()
        
        // Reset the UI
        currentImageBitmap = null
        binding.ivFoodImage.setImageResource(R.drawable.ic_image_placeholder)
        binding.btnAnalyzeFood.isEnabled = false
        hideResults()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

