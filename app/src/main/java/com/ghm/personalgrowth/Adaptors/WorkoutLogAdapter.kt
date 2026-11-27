package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.Workout
import com.ghm.personalgrowth.databinding.ItemWorkoutLogBinding

class WorkoutLogAdapter(
    private val onDelete: (Workout) -> Unit
) : ListAdapter<Workout, WorkoutLogAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemWorkoutLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemWorkoutLogBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(workout: Workout) {
            binding.workoutLabel.text = "${workout.exerciseName} · ${workout.durationMinutes} min"
            binding.workoutDelete.setOnClickListener { onDelete(workout) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Workout>() {
        override fun areItemsTheSame(oldItem: Workout, newItem: Workout): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Workout, newItem: Workout): Boolean =
            oldItem == newItem
    }
}
