package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.DailyNutrition
import com.ghm.personalgrowth.R

class MealLogAdapter(
    private val onDeleteClick: (Long) -> Unit
) : ListAdapter<DailyNutrition, MealLogAdapter.ViewHolder>(DiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_meal_log, parent, false)
        return ViewHolder(view, onDeleteClick)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    class ViewHolder(
        itemView: View,
        private val onDeleteClick: (Long) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        
        private val tvMealType: TextView = itemView.findViewById(R.id.tvMealType)
        private val tvFoodName: TextView = itemView.findViewById(R.id.tvFoodName)
        private val tvCalories: TextView = itemView.findViewById(R.id.tvCalories)
        private val tvMacros: TextView = itemView.findViewById(R.id.tvMacros)
        private val btnDelete: View = itemView.findViewById(R.id.btnDelete)
        
        fun bind(nutrition: DailyNutrition) {
            tvMealType.text = getMealIcon(nutrition.mealType)
            tvFoodName.text = nutrition.foodName
            tvCalories.text = "${nutrition.calories.toInt()} kcal"
            tvMacros.text = "P: ${nutrition.protein.toInt()}g | C: ${nutrition.carbs.toInt()}g | F: ${nutrition.fat.toInt()}g"
            
            btnDelete.setOnClickListener {
                onDeleteClick(nutrition.id)
            }
        }
        
        private fun getMealIcon(mealType: String): String {
            return when (mealType) {
                "Breakfast" -> "🌅 Breakfast"
                "Lunch" -> "🍽️ Lunch"
                "Dinner" -> "🌙 Dinner"
                "Snack" -> "🍎 Snack"
                else -> mealType
            }
        }
    }
    
    class DiffCallback : DiffUtil.ItemCallback<DailyNutrition>() {
        override fun areItemsTheSame(oldItem: DailyNutrition, newItem: DailyNutrition): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: DailyNutrition, newItem: DailyNutrition): Boolean {
            return oldItem == newItem
        }
    }
}

