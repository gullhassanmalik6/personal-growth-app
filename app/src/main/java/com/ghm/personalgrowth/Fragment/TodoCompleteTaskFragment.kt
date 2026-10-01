/*
// File: app/src/main/java/com/ghm/personalgrowth/Fragment/TodoCompleteTaskFragment.kt
package com.ghm.personalgrowth.Fragment

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.lifecycleScope
import androidx.navigation.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ghm.personalgrowth.Adaptors.TaskAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.TaskDatabase
import com.ghm.personalgrowth.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TodoCompleteTaskFragment : Fragment() {

    private lateinit var taskAdapter: TaskAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var database: TaskDatabase
    private lateinit var fab: FloatingActionButton
    private lateinit var emptyView: LinearLayout
    private lateinit var buttonCreateTask: Button

    @SuppressLint("MissingInflatedId")
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        val view = inflater.inflate(R.layout.fragment_todo_complete_task, container, false)

        // Initialize views
        recyclerView = view.findViewById(R.id.recyclerViewCompletedTasks)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        database = (requireActivity().application as MyApp).database

        fab = view.findViewById(R.id.fab_complete_task)
        fab.setOnClickListener {
            // Navigate to Create Task Fragment
            view.findNavController().navigate(R.id.action_todoCompleteTaskFragment_to_createTask_Fragment)
        }

        // Handle empty state view
        emptyView = view.findViewById(R.id.emptyView)


        loadCompletedTasks() // Load completed tasks on view creation

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Optionally, you can set up fragment result listeners here if needed
    }

    // Function to load and display completed tasks
    private fun loadCompletedTasks() {
        lifecycleScope.launch {
            // Fetch completed tasks from the database
            val tasks = withContext(Dispatchers.IO) {
                database.taskDao().getCompletedTasks()
            }

            // Show or hide the RecyclerView and empty view based on whether tasks exist
            if (tasks.isEmpty()) {
                recyclerView.visibility = View.GONE
                emptyView.visibility = View.VISIBLE
            } else {
                recyclerView.visibility = View.VISIBLE
                emptyView.visibility = View.GONE

                // Initialize TaskAdapter with completed tasks
                taskAdapter = TaskAdapter(
                    tasks,
                    onTaskClick = { task ->
                        // Navigate to Update/Delete Task Fragment with the task ID
                        val action = TodoCompleteTaskFragmentDirections
                            .actionTodoCompleteTaskFragmentToUpdateDeleteTaskFragment(task.id)
                        view?.findNavController()?.navigate(action)
                    },
                    onTaskCheckedChange = { task, isChecked ->
                        // When task is marked as incomplete, move it back to incomplete tasks
                        lifecycleScope.launch(Dispatchers.IO) {
                            database.taskDao().updateTask(task.copy(isCompleted = isChecked))
                        }
                        loadCompletedTasks() // Refresh the completed task list
                    }
                )

                recyclerView.adapter = taskAdapter
            }
        }
    }

    // Ensure that the task list is refreshed when the fragment resumes
    override fun onResume() {
        super.onResume()
        loadCompletedTasks() // Reload tasks when coming back to this fragment
    }
}
*/

package com.ghm.personalgrowth.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.TaskAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.Database.TaskDatabase
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentTodoCompleteTaskBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TodoCompleteTaskFragment : Fragment() {

    private var _binding: FragmentTodoCompleteTaskBinding? = null
    private val binding get() = _binding!!
    private lateinit var taskAdapter: TaskAdapter
    private lateinit var database: TaskDatabase

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodoCompleteTaskBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

//        database = (requireActivity().application as MyApp).database
        database = (requireActivity().application as MyApp).taskDatabase

        setupRecyclerView()
        setupFab()
        loadCompletedTasks()
    }

    private fun setupRecyclerView() {
        binding.recyclerViewCompletedTasks.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun setupFab() {
        binding.fabCompleteTask.setOnClickListener {
            findNavController().navigate(R.id.action_todoCompleteTaskFragment_to_createTask_Fragment)
        }
    }

    private fun loadCompletedTasks() {
        lifecycleScope.launch {
            val tasks = withContext(Dispatchers.IO) {
                database.taskDao().getCompletedTasks()
            }

            if (tasks.isEmpty()) {
                showEmptyState()
            } else {
                showTaskList(tasks)
            }
        }
    }

    private fun showEmptyState() {
        binding.recyclerViewCompletedTasks.visibility = View.GONE
        binding.emptyView.visibility = View.VISIBLE
    }

    private fun showTaskList(tasks: List<Task>) {
        binding.recyclerViewCompletedTasks.visibility = View.VISIBLE
        binding.emptyView.visibility = View.GONE

        taskAdapter = TaskAdapter(
            tasks,
            onTaskClick = { task ->
                val action = TodoCompleteTaskFragmentDirections
                    .actionTodoCompleteTaskFragmentToUpdateDeleteTaskFragment(task.id)
                findNavController().navigate(action)
            },
            onTaskCheckedChange = { task, isChecked ->
                lifecycleScope.launch(Dispatchers.IO) {
                    database.taskDao().updateTask(task.copy(isCompleted = isChecked))
                }
                loadCompletedTasks()
            }
        )

        binding.recyclerViewCompletedTasks.adapter = taskAdapter
    }

    override fun onResume() {
        super.onResume()
        loadCompletedTasks()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}