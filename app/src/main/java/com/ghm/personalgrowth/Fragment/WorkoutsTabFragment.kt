package com.ghm.personalgrowth.Fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.WorkoutAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.FitnessDatabase
import com.ghm.personalgrowth.Database.Workout
import com.ghm.personalgrowth.databinding.TabWorkoutsBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class WorkoutsTabFragment : Fragment() {
    
    private var _binding: TabWorkoutsBinding? = null
    private val binding get() = _binding!!
    private lateinit var fitnessDatabase: FitnessDatabase
    private lateinit var workoutAdapter: WorkoutAdapter
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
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
        
        fitnessDatabase = (requireActivity().application as MyApp).fitnessDatabase
        
        setupWorkoutRecyclerView()
        setupClickListeners()
        loadData()
    }
    
    private fun setupWorkoutRecyclerView() {
        workoutAdapter = WorkoutAdapter(
            workouts = emptyList(),
            onDeleteWorkout = { workout ->
                confirmDeleteWorkout(workout)
            }
        )
        
        binding.rvWorkouts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = workoutAdapter
        }
    }
    
    private fun setupClickListeners() {
        binding.btnAddWorkout.setOnClickListener {
            showWorkoutDialog()
        }
    }
    
    private fun loadData() {
        lifecycleScope.launch {
            // Load all workouts
            val workouts = fitnessDatabase.fitnessDao().getAllWorkouts(30)
            
            if (workouts.isEmpty()) {
                binding.tvNoWorkouts.visibility = View.VISIBLE
                binding.rvWorkouts.visibility = View.GONE
            } else {
                binding.tvNoWorkouts.visibility = View.GONE
                binding.rvWorkouts.visibility = View.VISIBLE
                workoutAdapter.updateWorkouts(workouts)
            }
            
            // Calculate weekly stats
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -7)
            val weekAgo = dateFormat.format(calendar.time)
            
            val workoutsThisWeek = fitnessDatabase.fitnessDao()
                .getWorkoutByDate(weekAgo)
            
            binding.tvWorkoutsThisWeek.text = workoutsThisWeek.size.toString()
            
            val totalDuration = workoutsThisWeek.sumOf { it.durationMinutes }
            binding.tvTotalDuration.text = "${totalDuration}min"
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
        lifecycleScope.launch {
            val currentDate = Date()
            val workout = Workout(
                workoutType = workoutType,
                exerciseName = exerciseName,
                durationMinutes = duration,
                sets = sets,
                reps = reps,
                distanceKm = distance,
                caloriesBurned = caloriesBurned,
                notes = notes,
                date = currentDate,
                dateString = dateFormat.format(currentDate)
            )
            
            fitnessDatabase.fitnessDao().insertWorkout(workout)
            
            Toast.makeText(
                requireContext(),
                "💪 Workout logged successfully!",
                Toast.LENGTH_SHORT
            ).show()
            
            loadData() // Refresh list
        }
    }
    
    private fun confirmDeleteWorkout(workout: Workout) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Workout")
            .setMessage("Are you sure you want to delete this workout?")
            .setPositiveButton("Delete") { _, _ ->
                deleteWorkout(workout)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun deleteWorkout(workout: Workout) {
        lifecycleScope.launch {
            fitnessDatabase.fitnessDao().deleteWorkout(workout)
            Toast.makeText(requireContext(), "Workout deleted", Toast.LENGTH_SHORT).show()
            loadData()
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

