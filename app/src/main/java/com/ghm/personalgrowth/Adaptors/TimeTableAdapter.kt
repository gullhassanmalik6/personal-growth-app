package com.ghm.personalgrowth.Adaptors

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.Database.TimeTable

class TimeTableAdapter(private val timeTableList: List<TimeTable>) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // Define constants for view types
    companion object {
        private const val VIEW_TYPE_DAY_HEADER = 0
        private const val VIEW_TYPE_TASK = 1
    }

    // Since we don't have isHeader flag, we'll determine header rows by checking if day is set but title is empty
    override fun getItemViewType(position: Int): Int {
        val item = timeTableList[position]
        return if (item.day.isNotEmpty() && item.title.isEmpty()) VIEW_TYPE_DAY_HEADER else VIEW_TYPE_TASK
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_DAY_HEADER) {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_day_header, parent, false)
            DayViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_timetable, parent, false)
            TaskViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = timeTableList[position]
        if (holder is DayViewHolder) {
            holder.bind(item.day)
        } else if (holder is TaskViewHolder) {
            holder.bind(item)
        }
    }

    override fun getItemCount(): Int = timeTableList.size

    // ViewHolder for Day Headers
    class DayViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dayTextView: TextView = itemView.findViewById(R.id.tvDayHeader)

        fun bind(day: String) {
            dayTextView.text = day
        }
    }

    // ViewHolder for Tasks
    class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val taskTextView: TextView = itemView.findViewById(R.id.tvTask)
        private val timeTextView: TextView = itemView.findViewById(R.id.tvTime)

        fun bind(timeTable: TimeTable) {
            taskTextView.text = timeTable.title.ifEmpty { "To do" }
            timeTextView.text = "${timeTable.startTime}".ifEmpty { "Time not set" }
        }
    }
}