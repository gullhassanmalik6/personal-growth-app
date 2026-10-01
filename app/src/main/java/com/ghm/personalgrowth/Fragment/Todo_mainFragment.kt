// File: app/src/main/java/com/ghm/personalgrowth/Fragment/Todo_mainFragment.kt

package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.lifecycleScope
import androidx.navigation.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.TaskAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.TaskDatabase
import com.ghm.personalgrowth.R
import androidx.lifecycle.ViewModelProvider
import com.ghm.personalgrowth.viewmodel.TaskViewModel
import com.ghm.personalgrowth.viewmodel.TaskViewModelFactory
import com.ghm.personalgrowth.databinding.FragmentTodoMainBinding

class Todo_mainFragment : Fragment() {

    private var _binding: FragmentTodoMainBinding? = null
    private val binding get() = _binding!!
    private lateinit var taskAdapter: TaskAdapter
    private lateinit var taskViewModel: TaskViewModel
    private var isFabOpen = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodoMainBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModel
        val database = (requireActivity().application as MyApp).taskDatabase
        val factory = TaskViewModelFactory(database)
        taskViewModel = ViewModelProvider(this, factory)[TaskViewModel::class.java]

        // Initialize RecyclerView
        binding.recyclerViewTasks.layoutManager = LinearLayoutManager(requireContext())

        // Set up FABs
        binding.fabCreateTask.hide()
        binding.fabCompletedTask.hide()

        binding.fabMain.setOnClickListener {
            toggleFabMenu()
        }

        binding.fabCreateTask.setOnClickListener {
            view.findNavController().navigate(R.id.action_todo_mainFragment_to_createTask_Fragment)
            toggleFabMenu()
        }

        binding.fabCompletedTask.setOnClickListener {
            view.findNavController().navigate(R.id.action_todo_mainFragment_to_todoCompleteTaskFragment)
            toggleFabMenu()
        }

        // Initialize TaskAdapter
        taskAdapter = TaskAdapter(
            tasks = listOf(),
            onTaskClick = { task ->
                val bundle = Bundle()
                bundle.putInt("task_id", task.id)
                view.findNavController().navigate(R.id.action_todo_mainFragment_to_createTask_Fragment, bundle)
            },
            onTaskCheckedChange = { task, isChecked ->
                taskViewModel.toggleTaskCompletion(task)
                Toast.makeText(
                    requireContext(),
                    "Task marked as ${if (isChecked) "completed" else "incomplete"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )

        binding.recyclerViewTasks.adapter = taskAdapter

        // Observe ViewModel data
        observeViewModel()

        // Set up fragment result listeners
        setFragmentResultListener("task_update_key") { _, _ ->
            taskViewModel.loadAllTasks()
            Toast.makeText(requireContext(), "Task updated successfully", Toast.LENGTH_SHORT).show()
        }

        setFragmentResultListener("task_delete_key") { _, _ ->
            taskViewModel.loadAllTasks()
            Toast.makeText(requireContext(), "Task deleted successfully", Toast.LENGTH_SHORT).show()
        }

        // Initial load of tasks
        taskViewModel.loadAllTasks()
    }

    private fun observeViewModel() {
        taskViewModel.pendingTasks.observe(viewLifecycleOwner) { tasks ->
            taskAdapter.setTasks(tasks)
        }

        taskViewModel.taskStats.observe(viewLifecycleOwner) { stats ->
            updateProgressUI(stats)
        }
    }

    private fun updateProgressUI(stats: TaskViewModel.TaskStats) {
        binding.taskCompletion.text = "${stats.completedTasks}/${stats.totalTasks} Task Completed"
        binding.progressBar.progress = stats.completionPercentage
        binding.progressPercentage.text = "${stats.completionPercentage}%"
        binding.taskProgressComment.text = if (stats.completedTasks < stats.totalTasks) {
            "You are almost done, go ahead"
        } else {
            "All tasks completed!"
        }
    }

    private fun toggleFabMenu() {
        if (isFabOpen) {
            binding.fabCreateTask.hide()
            binding.fabCompletedTask.hide()
            isFabOpen = false
        } else {
            binding.fabCreateTask.show()
            binding.fabCompletedTask.show()
            isFabOpen = true
        }
    }

    override fun onResume() {
        super.onResume()
        taskViewModel.loadAllTasks()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

