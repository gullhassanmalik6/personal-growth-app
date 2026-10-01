// File: app/src/main/java/com/ghm/personalgrowth/Adaptors/TaskAdapter.kt
package com.ghm.personalgrowth.Adaptors

import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.R
import java.text.SimpleDateFormat
import java.util.*

class TaskAdapter(
    private var tasks: List<Task>,
    private val onTaskClick: (Task) -> Unit,
    private val onTaskCheckedChange: (Task, Boolean) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    // Map to keep track of countdown handlers for each position
    private val countdownHandlers = mutableMapOf<Int, Handler>()

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val taskName: TextView = itemView.findViewById(R.id.taskName)
        val taskDescription: TextView = itemView.findViewById(R.id.taskDescription)
        val taskDate: TextView = itemView.findViewById(R.id.taskDate)
        val remainingTime: TextView = itemView.findViewById(R.id.remainingTime)
        val taskCompletion: CheckBox = itemView.findViewById(R.id.taskCompletion)

        fun bind(task: Task, position: Int) {
            taskName.text = task.name
            taskDescription.text = task.description

            val dateFormat = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
            taskDate.text = task.selectedDate?.let { dateFormat.format(it) } ?: "No Date"

            // Prevent unwanted triggers
            taskCompletion.setOnCheckedChangeListener(null)
            taskCompletion.isChecked = task.isCompleted

            taskCompletion.setOnCheckedChangeListener { _, isChecked ->
                onTaskCheckedChange(task, isChecked)
            }

            itemView.setOnClickListener {
                onTaskClick(task)
            }

            // Handle Remaining Time or Days Left
            if (!task.isCompleted) {
                remainingTime.visibility = View.VISIBLE
                startCountdown(task, this, position)
            } else {
                remainingTime.visibility = View.GONE
                stopCountdown(position)
            }
        }

        private fun startCountdown(task: Task, holder: TaskViewHolder, position: Int) {
            // Cancel any existing handler for this position
            stopCountdown(position)

            val handler = Handler(Looper.getMainLooper())
            countdownHandlers[position] = handler

            handler.post(object : Runnable {
                override fun run() {
                    val currentTime = Date()

                    if (task.selectedDate != null) {
                        val selectedDateCalendar = Calendar.getInstance().apply {
                            time = task.selectedDate
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                        val currentDateCalendar = Calendar.getInstance().apply {
                            time = currentTime
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                        val differenceInMillis = selectedDateCalendar.timeInMillis - currentDateCalendar.timeInMillis
                        val differenceInDays = differenceInMillis / (24 * 60 * 60 * 1000)

                        if (differenceInDays > 0) {
                            holder.remainingTime.text = "Days left to start task: $differenceInDays"
                        } else if (differenceInDays == 0L) { // Fixed comparison
                            // Task is today
                            if (task.startTime != null && task.endTime != null) {
                                val startDateTime = combineDateAndTime(task.selectedDate, task.startTime)
                                val endDateTime = combineDateAndTime(task.selectedDate, task.endTime)

                                if (currentTime.before(endDateTime)) {
                                    val remainingMillis = endDateTime.time - currentTime.time
                                    if (remainingMillis > 0) {
                                        val hours = (remainingMillis / (1000 * 60 * 60)) % 24
                                        val minutes = (remainingMillis / (1000 * 60)) % 60
                                        val seconds = (remainingMillis / 1000) % 60
                                        holder.remainingTime.text =
                                            "Remaining time to complete task: %02dh %02dm %02ds".format(hours, minutes, seconds)
                                    } else {
                                        holder.remainingTime.text = "Time's up!"
                                    }
                                } else {
                                    holder.remainingTime.text = "Task has ended"
                                }
                            } else {
                                holder.remainingTime.text = "Task is today"
                            }
                        } else {
                            // Task has started or passed
                            if (task.endTime != null) {
                                val endDateTime = combineDateAndTime(task.selectedDate, task.endTime)
                                if (currentTime.before(endDateTime)) {
                                    val remaining = endDateTime.time - currentTime.time
                                    if (remaining > 0) {
                                        val hours = (remaining / (1000 * 60 * 60)) % 24
                                        val minutes = (remaining / (1000 * 60)) % 60
                                        val seconds = (remaining / 1000) % 60
                                        holder.remainingTime.text =
                                            "Remaining Time: %02dh %02dm %02ds".format(hours, minutes, seconds)
                                    } else {
                                        holder.remainingTime.text = "Time's up!"
                                    }
                                } else {
                                    holder.remainingTime.text = "Task has ended"
                                }
                            } else {
                                holder.remainingTime.text = "Task has started"
                            }
                        }
                    } else {
                        holder.remainingTime.text = "No Date Set"
                    }

                    handler.postDelayed(this, 1000) // Re-post every second
                }
            })
        }

        /**
         * Combines the date and time into a single Date object.
         * If timeValue is null, assigns a default time (e.g., 12:00 PM).
         */
        private fun combineDateAndTime(date: Date, timeValue: Date?): Date {
            val dateCalendar = Calendar.getInstance().apply {
                time = date
            }

            if (timeValue != null) {
                val timeCalendar = Calendar.getInstance().apply {
                    time = timeValue
                }

                dateCalendar.set(Calendar.HOUR_OF_DAY, timeCalendar.get(Calendar.HOUR_OF_DAY))
                dateCalendar.set(Calendar.MINUTE, timeCalendar.get(Calendar.MINUTE))
                dateCalendar.set(Calendar.SECOND, 0)
                dateCalendar.set(Calendar.MILLISECOND, 0)
            } else {
                // Assign default time (e.g., 12:00 PM) if not selected
                dateCalendar.set(Calendar.HOUR_OF_DAY, 12)
                dateCalendar.set(Calendar.MINUTE, 0)
                dateCalendar.set(Calendar.SECOND, 0)
                dateCalendar.set(Calendar.MILLISECOND, 0)
            }

            return dateCalendar.time
        }

        fun stopCountdown(position: Int) {
            countdownHandlers[position]?.removeCallbacksAndMessages(null)
            countdownHandlers.remove(position)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(tasks[position], position)
    }

    override fun getItemCount(): Int = tasks.size

    @Suppress("NotifyDataSetChanged")
    fun setTasks(newTasks: List<Task>) {
        tasks = newTasks
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: TaskViewHolder) {
        super.onViewRecycled(holder)
        val position = holder.adapterPosition
        if (position != RecyclerView.NO_POSITION) {
            holder.stopCountdown(position)
        }
    }
}
