package com.ghm.personalgrowth.Adaptors

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.ItemPlanTaskBinding

class PlanTaskAdapter(
    private val categoryLabel: (Task) -> String,
    private val categoryStyle: (Task) -> Style,
    private val timeLabel: (Task) -> String,
    private val scheduleLabel: (Task) -> String,
    private val onCheck: (Task) -> Unit,
    private val onOpen: (Task) -> Unit,
    private val onMore: (View, Task) -> Unit
) : ListAdapter<Task, PlanTaskAdapter.Holder>(Diff) {

    data class Style(
        val labelRes: Int,
        val foreground: Int,
        val pill: Int,
        val iconBg: Int,
        val icon: Int
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemPlanTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class Holder(
        private val binding: ItemPlanTaskBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(task: Task) {
            val style = categoryStyle(task)
            binding.taskTitle.text = task.name
            binding.taskTime.text = timeLabel(task)
            val schedule = scheduleLabel(task)
            binding.taskScheduleStatus.text = schedule
            binding.taskScheduleStatus.visibility = if (schedule.isBlank()) View.GONE else View.VISIBLE
            binding.taskIcon.setImageResource(style.icon)
            binding.taskIcon.background = rounded(style.iconBg)
            binding.taskCategory.text = categoryLabel(task)
            binding.taskCategory.setTextColor(style.foreground)
            binding.taskCategory.background = rounded(style.pill)
            if (task.isCompleted) {
                binding.taskCheck.setImageResource(R.drawable.ic_splash_check)
                binding.taskCheck.setBackgroundResource(R.drawable.bg_home_check_on)
            } else {
                binding.taskCheck.setImageDrawable(null)
                binding.taskCheck.setBackgroundResource(R.drawable.bg_home_check_off)
            }
            binding.taskCheck.setOnClickListener { onCheck(task) }
            binding.taskMore.setOnClickListener { onMore(it, task) }
            binding.root.setOnClickListener { onOpen(task) }
        }

        private fun rounded(color: Int): GradientDrawable {
            return GradientDrawable().apply {
                cornerRadius = 12f * binding.root.resources.displayMetrics.density
                setColor(color)
            }
        }
    }

    private object Diff : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem == newItem
    }
}
