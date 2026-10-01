package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.model.Hit

class FoodAdapter(private val foodList: List<Hit>) : RecyclerView.Adapter<FoodAdapter.FoodViewHolder>() {

    inner class FoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val foodLabel: TextView = itemView.findViewById(R.id.food_label)
        val foodImage: ImageView = itemView.findViewById(R.id.food_image)
        val etFoodAmount: EditText = itemView.findViewById(R.id.et_food_amount)
        val tvNutrientAdjusted: TextView = itemView.findViewById(R.id.tv_nutrient_adjusted)
        val toggleInputType: Spinner = itemView.findViewById(R.id.spinner_input_type)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_food, parent, false)
        return FoodViewHolder(view)
    }

    override fun onBindViewHolder(holder: FoodViewHolder, position: Int) {
        val food = foodList[position].food
        holder.foodLabel.text = food.label

        // Enhanced Glide implementation for food images
        Glide.with(holder.foodImage.context)
            .load(food.image)
            .placeholder(R.drawable.splash_fitness)
            .error(R.drawable.splash_fitness)
            .fallback(R.drawable.splash_fitness)
            .centerCrop()
            .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
            .skipMemoryCache(false)
            .thumbnail(0.1f)
            .into(holder.foodImage)

        // Set up the input type spinner
        val inputTypes = arrayOf("Quantity", "Weight (grams)")
        val adapter = ArrayAdapter(holder.itemView.context, android.R.layout.simple_spinner_item, inputTypes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        holder.toggleInputType.adapter = adapter

        holder.toggleInputType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                holder.etFoodAmount.hint = if (position == 0) "Enter quantity" else "Enter weight (g)"
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        holder.etFoodAmount.setOnEditorActionListener { v, _, _ ->
            val inputText = (v as EditText).text.toString()
            if (inputText.isNotEmpty()) {
                val inputValue = inputText.toDouble()

                // Check input type
                val multiplier = if (holder.toggleInputType.selectedItem == "Weight (grams)") {
                    inputValue / 100.0
                } else {
                    inputValue // For quantity, assume 1 unit = base nutrition
                }

                // Adjust nutritional details
                val adjustedCalories = food.nutrients.ENERC_KCAL * multiplier
                val adjustedProtein = food.nutrients.PROCNT * multiplier
                val adjustedCarbs = food.nutrients.CHOCDF * multiplier
                val adjustedFat = food.nutrients.FAT * multiplier

                holder.tvNutrientAdjusted.text = """
                    Adjusted Nutritional Info:
                    Calories: ${"%.2f".format(adjustedCalories)} kcal
                    Protein: ${"%.2f".format(adjustedProtein)} g
                    Carbs: ${"%.2f".format(adjustedCarbs)} g
                    Fat: ${"%.2f".format(adjustedFat)} g
                """.trimIndent()
            }
            true
        }
    }

    override fun getItemCount(): Int = foodList.size
}


