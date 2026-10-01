package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.R

class CalendarWeekAdapter(
    private val weekDates: List<Pair<String, String>>,
    private var selectedPosition: Int = -1,
    private val onDateClick: (Int) -> Unit
) : RecyclerView.Adapter<CalendarWeekAdapter.DayViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_day_date, parent, false)
        return DayViewHolder(view)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        val (day, date) = weekDates[position]
        holder.bind(day, date, position == selectedPosition)

        holder.itemView.setOnClickListener {
            setSelectedPosition(position)
            onDateClick(position)
        }
    }

    override fun getItemCount(): Int = weekDates.size

    fun setSelectedPosition(position: Int) {
        if (selectedPosition != position) {
            val previousPosition = selectedPosition
            selectedPosition = position
            notifyItemChanged(previousPosition)
            notifyItemChanged(selectedPosition)
        }
    }

    fun getWeekDates(): List<Pair<String, String>> = weekDates

    fun getSelectedPosition(): Int = selectedPosition

    inner class DayViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dayText: TextView = itemView.findViewById(R.id.day_text)
        private val dateText: TextView = itemView.findViewById(R.id.date_text)

        fun bind(day: String, date: String, isSelected: Boolean) {
            dayText.text = day
            dateText.text = date

            if (isSelected) {
                itemView.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, R.color.selected_day_color)
                )
                dayText.setTextColor(
                    ContextCompat.getColor(itemView.context, R.color.selected_day_text_color)
                )
                dateText.setTextColor(
                    ContextCompat.getColor(itemView.context, R.color.selected_day_text_color)
                )
            } else {
                itemView.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, android.R.color.transparent)
                )
                dayText.setTextColor(
                    ContextCompat.getColor(itemView.context, R.color.unselected_day_text_color)
                )
                dateText.setTextColor(
                    ContextCompat.getColor(itemView.context, R.color.unselected_day_text_color)
                )
            }
        }
    }
}
