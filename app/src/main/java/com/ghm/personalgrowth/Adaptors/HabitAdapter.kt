package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.Habit
import com.ghm.personalgrowth.R
import java.text.SimpleDateFormat
import java.util.*

class HabitAdapter(
    private var habits: List<Habit>,
    private val onHabitChecked: (Habit, Boolean) -> Unit,
    private val onHabitDelete: (Habit) -> Unit
) : RecyclerView.Adapter<HabitAdapter.HabitViewHolder>() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    inner class HabitViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val habitCheckbox: CheckBox = itemView.findViewById(R.id.habitCheckbox)
        val habitIcon: TextView = itemView.findViewById(R.id.habitIcon)
        val habitName: TextView = itemView.findViewById(R.id.habitName)
        val tvCurrentStreak: TextView = itemView.findViewById(R.id.tvCurrentStreak)
        val tvBestStreak: TextView = itemView.findViewById(R.id.tvBestStreak)
        val tvTargetFrequency: TextView = itemView.findViewById(R.id.tvTargetFrequency)
        val btnDeleteHabit: ImageButton = itemView.findViewById(R.id.btnDeleteHabit)

        fun bind(habit: Habit) {
            habitName.text = habit.name
            habitIcon.text = habit.icon
            
            // Format streaks
            val currentStreakText = if (habit.currentStreak > 0) {
                "${habit.currentStreak} ${if (habit.currentStreak == 1) "day" else "days"}"
            } else {
                "0 days"
            }
            tvCurrentStreak.text = currentStreakText
            tvBestStreak.text = habit.bestStreak.toString()

            // Target frequency
            val frequencyText = when (habit.targetFrequency) {
                7 -> "Target: Daily"
                in 4..6 -> "Target: ${habit.targetFrequency}x per week"
                in 1..3 -> "Target: ${habit.targetFrequency}x per week"
                else -> "Target: Custom"
            }
            tvTargetFrequency.text = frequencyText

            // Check if completed today
            val today = dateFormat.format(Date())
            val lastCompleted = habit.lastCompletedDate?.let { dateFormat.format(it) }
            val isCompletedToday = lastCompleted == today

            // Set checkbox state without triggering listener
            habitCheckbox.setOnCheckedChangeListener(null)
            habitCheckbox.isChecked = isCompletedToday

            // Set checkbox listener
            habitCheckbox.setOnCheckedChangeListener { _, isChecked ->
                onHabitChecked(habit, isChecked)
            }

            // Delete button
            btnDeleteHabit.setOnClickListener {
                onHabitDelete(habit)
            }

            // Highlight active streaks
            if (habit.currentStreak >= 7) {
                tvCurrentStreak.setTextColor(itemView.context.getColor(android.R.color.holo_orange_dark))
            } else if (habit.currentStreak >= 3) {
                tvCurrentStreak.setTextColor(itemView.context.getColor(android.R.color.holo_orange_light))
            } else {
                tvCurrentStreak.setTextColor(itemView.context.getColor(android.R.color.darker_gray))
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_habit, parent, false)
        return HabitViewHolder(view)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        holder.bind(habits[position])
    }

    override fun getItemCount(): Int = habits.size

    fun updateHabits(newHabits: List<Habit>) {
        habits = newHabits
        notifyDataSetChanged()
    }
}

