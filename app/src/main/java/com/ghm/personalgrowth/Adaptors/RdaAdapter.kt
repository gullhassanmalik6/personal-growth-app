package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.model.Nutrient

class RdaAdapter(private val nutrientList: List<Nutrient>) :
    RecyclerView.Adapter<RdaAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNutrientName: TextView = view.findViewById(R.id.tv_nutrient_name)
        val tvNutrientAmount: TextView = view.findViewById(R.id.tv_nutrient_amount)
        val tvFoodSources: TextView = view.findViewById(R.id.tv_food_sources)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_nutrient, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val nutrient = nutrientList[position]
        holder.tvNutrientName.text = nutrient.name
        holder.tvNutrientAmount.text = nutrient.amount
        holder.tvFoodSources.text = nutrient.sources
    }

    override fun getItemCount() = nutrientList.size
}
