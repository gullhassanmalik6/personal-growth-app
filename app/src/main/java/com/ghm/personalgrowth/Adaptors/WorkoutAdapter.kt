package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.Workout
import com.ghm.personalgrowth.R
import java.text.SimpleDateFormat
import java.util.*

class WorkoutAdapter(
    private var workouts: List<Workout>,
    private val onDeleteWorkout: (Workout) -> Unit
) : RecyclerView.Adapter<WorkoutAdapter.WorkoutViewHolder>() {

    private val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    inner class WorkoutViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvWorkoutType: TextView = itemView.findViewById(R.id.tvWorkoutType)
        val tvWorkoutDate: TextView = itemView.findViewById(R.id.tvWorkoutDate)
        val tvExerciseName: TextView = itemView.findViewById(R.id.tvExerciseName)
        val tvDuration: TextView = itemView.findViewById(R.id.tvDuration)
        val tvSetsReps: TextView = itemView.findViewById(R.id.tvSetsReps)
        val tvDistance: TextView = itemView.findViewById(R.id.tvDistance)
        val tvCalories: TextView = itemView.findViewById(R.id.tvCalories)
        val tvNotes: TextView = itemView.findViewById(R.id.tvNotes)
        val layoutSetsRepsDisplay: LinearLayout = itemView.findViewById(R.id.layoutSetsRepsDisplay)
        val layoutDistanceDisplay: LinearLayout = itemView.findViewById(R.id.layoutDistanceDisplay)
        val layoutCaloriesDisplay: LinearLayout = itemView.findViewById(R.id.layoutCaloriesDisplay)
        val btnDeleteWorkout: AppCompatButton = itemView.findViewById(R.id.btnDeleteWorkout)

        fun bind(workout: Workout) {
            tvWorkoutType.text = workout.workoutType
            tvExerciseName.text = workout.exerciseName
            tvWorkoutDate.text = dateFormat.format(workout.date)
            tvDuration.text = "${workout.durationMinutes} min"

            // Show sets/reps for strength training
            if (workout.sets != null && workout.reps != null) {
                layoutSetsRepsDisplay.visibility = View.VISIBLE
                layoutDistanceDisplay.visibility = View.GONE
                tvSetsReps.text = "${workout.sets} × ${workout.reps}"
            } 
            // Show distance for cardio
            else if (workout.distanceKm != null) {
                layoutSetsRepsDisplay.visibility = View.GONE
                layoutDistanceDisplay.visibility = View.VISIBLE
                tvDistance.text = String.format("%.1f km", workout.distanceKm)
            } 
            // Hide both if neither
            else {
                layoutSetsRepsDisplay.visibility = View.GONE
                layoutDistanceDisplay.visibility = View.GONE
            }

            // Show calories if available
            if (workout.caloriesBurned != null && workout.caloriesBurned!! > 0) {
                layoutCaloriesDisplay.visibility = View.VISIBLE
                tvCalories.text = "${workout.caloriesBurned} kcal"
            } else {
                layoutCaloriesDisplay.visibility = View.GONE
            }

            // Show notes if available
            if (workout.notes != null && workout.notes!!.isNotBlank()) {
                tvNotes.visibility = View.VISIBLE
                tvNotes.text = workout.notes
            } else {
                tvNotes.visibility = View.GONE
            }

            // Delete button
            btnDeleteWorkout.setOnClickListener {
                onDeleteWorkout(workout)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkoutViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_workout, parent, false)
        return WorkoutViewHolder(view)
    }

    override fun onBindViewHolder(holder: WorkoutViewHolder, position: Int) {
        holder.bind(workouts[position])
    }

    override fun getItemCount(): Int = workouts.size

    fun updateWorkouts(newWorkouts: List<Workout>) {
        workouts = newWorkouts
        notifyDataSetChanged()
    }
}

