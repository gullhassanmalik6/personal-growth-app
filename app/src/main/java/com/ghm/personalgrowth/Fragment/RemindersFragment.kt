package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentRemindersBinding
import com.ghm.personalgrowth.viewmodel.TaskViewModel
import com.ghm.personalgrowth.viewmodel.TaskViewModelFactory
import java.text.SimpleDateFormat
import java.util.Locale

class RemindersFragment : Fragment() {

    private var _binding: FragmentRemindersBinding? = null
    private val binding get() = _binding!!
    private lateinit var taskViewModel: TaskViewModel
    private val timeFormat = SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRemindersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = requireActivity().application as MyApp
        taskViewModel = ViewModelProvider(
            this,
            TaskViewModelFactory(app.taskDatabase)
        )[TaskViewModel::class.java]

        binding.btnBackReminders.setOnClickListener { findNavController().navigateUp() }
        binding.openPlanButton.setOnClickListener {
            findNavController().navigate(R.id.planHubFragment)
        }
        binding.remindersList.layoutManager = LinearLayoutManager(requireContext())
        taskViewModel.tasks.observe(viewLifecycleOwner) { tasks ->
            val now = System.currentTimeMillis()
            val upcoming = tasks.orEmpty()
                .filter { task ->
                    task.alertEnabled &&
                        !task.isCompleted &&
                        task.reminderTime != null &&
                        (task.reminderTime?.time ?: 0L) >= now
                }
                .sortedBy { it.reminderTime?.time ?: Long.MAX_VALUE }
            bindList(upcoming)
        }
        taskViewModel.loadAllTasks()
    }

    private fun bindList(tasks: List<Task>) {
        val current = _binding ?: return
        if (tasks.isEmpty()) {
            current.remindersList.visibility = View.GONE
            com.ghm.personalgrowth.utils.UiStateViews.showEmpty(
                emptyRoot = current.emptyRemindersInclude.root,
                title = getString(R.string.reminders_empty_title),
                body = getString(R.string.reminders_empty_body),
                actionLabel = getString(R.string.reminders_empty_action),
                onAction = { findNavController().navigate(R.id.planHubFragment) }
            )
            return
        }
        com.ghm.personalgrowth.utils.UiStateViews.hideAll(
            emptyRoot = current.emptyRemindersInclude.root,
            loadingRoot = null,
            errorRoot = null
        )
        current.remindersList.visibility = View.VISIBLE
        current.remindersList.adapter = object : RecyclerView.Adapter<ReminderHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReminderHolder {
                val view = layoutInflater.inflate(R.layout.item_reminder, parent, false)
                return ReminderHolder(view)
            }

            override fun onBindViewHolder(holder: ReminderHolder, position: Int) {
                val task = tasks[position]
                holder.title.text = task.name
                holder.time.text = task.reminderTime?.let { timeFormat.format(it) }.orEmpty()
                holder.body.text = task.description
                holder.body.visibility =
                    if (task.description.isBlank()) View.GONE else View.VISIBLE
            }

            override fun getItemCount(): Int = tasks.size
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class ReminderHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.reminderTitle)
        val time: TextView = view.findViewById(R.id.reminderTime)
        val body: TextView = view.findViewById(R.id.reminderBody)
    }
}
