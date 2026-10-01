package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.ghm.personalgrowth.databinding.DialogWorkoutBinding
import java.util.Date

class WorkoutDialogFragment : DialogFragment() {

    interface OnWorkoutSavedListener {
        fun onWorkoutSaved(
            workoutType: String,
            exerciseName: String,
            duration: Int,
            sets: Int?,
            reps: Int?,
            distance: Double?,
            caloriesBurned: Int?,
            notes: String?
        )
    }

    private var _binding: DialogWorkoutBinding? = null
    private val binding get() = _binding!!
    private var listener: OnWorkoutSavedListener? = null

    fun setOnWorkoutSavedListener(listener: OnWorkoutSavedListener) {
        this.listener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogWorkoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupWorkoutTypeSpinner()
        setupClickListeners()
    }

    private fun setupWorkoutTypeSpinner() {
        val workoutTypes = arrayOf(
            "Strength Training",
            "Cardio",
            "Flexibility",
            "Sports",
            "Other"
        )

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            workoutTypes
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerWorkoutType.adapter = adapter

        // Show/hide fields based on workout type
        binding.spinnerWorkoutType.setOnItemSelectedListener(
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    when (workoutTypes[position]) {
                        "Strength Training" -> {
                            binding.layoutSetsReps.visibility = View.VISIBLE
                            binding.layoutDistance.visibility = View.GONE
                        }
                        "Cardio" -> {
                            binding.layoutSetsReps.visibility = View.GONE
                            binding.layoutDistance.visibility = View.VISIBLE
                        }
                        else -> {
                            binding.layoutSetsReps.visibility = View.GONE
                            binding.layoutDistance.visibility = View.GONE
                        }
                    }
                }

                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                    // Do nothing
                }
            }
        )
    }

    private fun setupClickListeners() {
        binding.btnSaveWorkout.setOnClickListener {
            saveWorkout()
        }

        binding.btnCancelWorkout.setOnClickListener {
            dismiss()
        }
    }

    private fun saveWorkout() {
        val workoutType = binding.spinnerWorkoutType.selectedItem.toString()
        val exerciseName = binding.etExerciseName.text.toString().trim()
        val durationText = binding.etDuration.text.toString().trim()

        // Validate required fields
        if (exerciseName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter exercise name", Toast.LENGTH_SHORT).show()
            return
        }

        if (durationText.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter duration", Toast.LENGTH_SHORT).show()
            return
        }

        val duration = durationText.toIntOrNull() ?: 0
        if (duration <= 0) {
            Toast.makeText(requireContext(), "Duration must be greater than 0", Toast.LENGTH_SHORT).show()
            return
        }

        // Get optional fields
        val sets = binding.etSets.text.toString().toIntOrNull()
        val reps = binding.etReps.text.toString().toIntOrNull()
        val distance = binding.etDistance.text.toString().toDoubleOrNull()
        val caloriesBurned = binding.etCaloriesBurned.text.toString().toIntOrNull()
        val notes = binding.etNotes.text.toString().trim().ifEmpty { null }

        // Callback to parent
        listener?.onWorkoutSaved(
            workoutType = workoutType,
            exerciseName = exerciseName,
            duration = duration,
            sets = sets,
            reps = reps,
            distance = distance,
            caloriesBurned = caloriesBurned,
            notes = notes
        )

        dismiss()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

