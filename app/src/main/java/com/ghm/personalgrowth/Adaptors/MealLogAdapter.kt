package com.ghm.personalgrowth.Adaptors

import com.ghm.personalgrowth.ui.PgColors

import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.DailyNutrition
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.ItemMealLogBinding
import java.text.SimpleDateFormat
import java.util.Locale

class MealLogAdapter(
    private val onClick: (DailyNutrition) -> Unit
) : ListAdapter<DailyNutrition, MealLogAdapter.Holder>(Diff) {

    private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemMealLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemMealLogBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(meal: DailyNutrition) {
            val accent = accentFor(meal.mealType)
            binding.mealType.text = meal.mealType
            binding.mealDetail.text = meal.foodName
            binding.mealTime.text = timeFormat.format(meal.timestamp)
            binding.mealCalories.text = binding.root.context.getString(
                R.string.nutrition_kcal_meal,
                meal.calories.toInt()
            )
            binding.mealIcon.imageTintList = ColorStateList.valueOf(accent)
            binding.mealIconWrap.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(soft(accent))
            }
            binding.root.setOnClickListener { onClick(meal) }
        }

        private fun accentFor(type: String): Int {
            return when (type.lowercase(Locale.US)) {
                "breakfast" -> PgColors.amber
                "lunch" -> PgColors.success
                "dinner" -> PgColors.indigo
                else -> PgColors.skyBright
            }
        }

        private fun soft(color: Int): Int {
            val a = 0x22
            return (a shl 24) or (color and 0x00FFFFFF)
        }
    }

    private object Diff : DiffUtil.ItemCallback<DailyNutrition>() {
        override fun areItemsTheSame(oldItem: DailyNutrition, newItem: DailyNutrition): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: DailyNutrition, newItem: DailyNutrition): Boolean =
            oldItem == newItem
    }
}
