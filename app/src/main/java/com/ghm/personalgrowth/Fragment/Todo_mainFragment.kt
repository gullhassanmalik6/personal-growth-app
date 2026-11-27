package com.ghm.personalgrowth.Fragment

import com.ghm.personalgrowth.ui.PgColors

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.Navigation
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ghm.personalgrowth.Adaptors.PlanTaskAdapter
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentTodoMainBinding
import com.ghm.personalgrowth.utils.TaskReminders
import com.ghm.personalgrowth.viewmodel.TaskViewModel
import com.ghm.personalgrowth.viewmodel.TaskViewModelFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class Todo_mainFragment : Fragment() {

    private var _binding: FragmentTodoMainBinding? = null
    private val binding get() = _binding!!
    private lateinit var taskViewModel: TaskViewModel
    private lateinit var taskAdapter: PlanTaskAdapter
    private var allTasks: List<Task> = emptyList()
    private var filter = "all"
    private val selectedDay: Calendar = Calendar.getInstance().apply { clearTime() }
    private lateinit var weekStart: Calendar
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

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
        val database = (requireActivity().application as MyApp).taskDatabase
        taskViewModel = ViewModelProvider(
            this,
            TaskViewModelFactory(database)
        )[TaskViewModel::class.java]
        weekStart = startOfWeek(selectedDay)

        binding.monthButton.setOnClickListener { pickDate() }
        val embedded = parentFragment is PlanHubFragment
        binding.timetableButton.visibility = if (embedded) View.GONE else View.VISIBLE
        binding.timetableButton.setOnClickListener {
            val host = parentFragment as? PlanModuleHost
            if (host != null) {
                host.openSection(PlanHubFragment.SECTION_SCHEDULE)
            } else {
                findNavController().navigate(R.id.goal_mainFragment)
            }
        }
        binding.addTaskButton.setOnClickListener { openCreate() }
        taskAdapter = PlanTaskAdapter(
            categoryLabel = { getString(styleFor(categoryOf(it)).label) },
            categoryStyle = {
                val style = styleFor(categoryOf(it))
                PlanTaskAdapter.Style(
                    labelRes = style.label,
                    foreground = style.foreground,
                    pill = style.pill,
                    iconBg = style.iconBg,
                    icon = style.icon
                )
            },
            timeLabel = { timeLabel(it) },
            onCheck = { task ->
                val updated = task.copy(isCompleted = !task.isCompleted)
                TaskReminders.sync(requireContext().applicationContext, updated, task.name)
                taskViewModel.toggleTaskCompletion(task)
            },
            onOpen = { openEdit(it) },
            onMore = { view, task -> showTaskMenu(view, task) }
        )
        binding.taskList.layoutManager = LinearLayoutManager(requireContext())
        binding.taskList.adapter = taskAdapter
        wireChips()
        renderWeek()

        taskViewModel.tasks.observe(viewLifecycleOwner) { tasks ->
            allTasks = tasks.orEmpty()
            renderTasks()
            renderSummary()
        }
        setFragmentResultListener("task_update_key") { _, _ -> taskViewModel.loadAllTasks() }
        setFragmentResultListener("task_delete_key") { _, _ -> taskViewModel.loadAllTasks() }
        taskViewModel.loadAllTasks()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) taskViewModel.loadAllTasks()
    }

    private fun wireChips() {
        val chips = listOf(
            Chip("all", binding.chipAll, binding.chipAllIcon, binding.chipAllLabel, PgColors.navy),
            Chip("health", binding.chipHealth, binding.chipHealthIcon, binding.chipHealthLabel, PgColors.success),
            Chip("wellness", binding.chipWellness, binding.chipWellnessIcon, binding.chipWellnessLabel, PgColors.purple),
            Chip("productivity", binding.chipProductivity, binding.chipProductivityIcon, binding.chipProductivityLabel, PgColors.sky),
            Chip("habits", binding.chipHabits, binding.chipHabitsIcon, binding.chipHabitsLabel, PgColors.rose)
        )
        chips.forEach { chip ->
            chip.root.setOnClickListener {
                filter = chip.key
                styleChips(chips)
                renderTasks()
            }
        }
        styleChips(chips)
    }

    private fun styleChips(chips: List<Chip>) {
        chips.forEach { chip ->
            val selected = chip.key == filter
            chip.root.setBackgroundResource(
                if (selected) R.drawable.bg_plan_chip_on else R.drawable.bg_plan_chip_off
            )
            chip.label.setTextColor(if (selected) Color.WHITE else PgColors.navy)
            chip.icon.setColorFilter(if (selected) Color.WHITE else chip.accent)
        }
    }

    private fun renderWeek() {
        binding.monthLabel.text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(selectedDay.time)
        binding.weekRow.removeAllViews()
        val dayName = SimpleDateFormat("EEE", Locale.getDefault())
        val dayNum = SimpleDateFormat("d", Locale.getDefault())
        for (index in 0..6) {
            val day = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, index) }
            val selected = sameDay(day, selectedDay)
            val cell = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                val params = LinearLayout.LayoutParams(0, dp(68), 1f)
                if (index > 0) params.marginStart = dp(4)
                layoutParams = params
                setBackgroundResource(if (selected) R.drawable.bg_plan_day_on else R.drawable.bg_plan_day_off)
                setOnClickListener {
                    selectedDay.timeInMillis = day.timeInMillis
                    renderWeek()
                    renderTasks()
                }
            }
            cell.addView(dayLabel(dayName.format(day.time), selected, 11f, false))
            cell.addView(dayLabel(dayNum.format(day.time), selected, 16f, true))
            binding.weekRow.addView(cell)
        }
    }

    private fun dayLabel(value: String, selected: Boolean, size: Float, bold: Boolean): TextView {
        return TextView(requireContext()).apply {
            text = value
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(
                when {
                    selected -> Color.WHITE
                    bold -> requireContext().getColor(R.color.pg_navy)
                    else -> requireContext().getColor(R.color.pg_muted)
                }
            )
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    }

    private fun renderTasks() {
        if (allTasks.isEmpty()) {
            binding.taskCount.text = getString(R.string.plan_tasks_count, 0, 0)
            binding.taskList.visibility = View.GONE
            taskAdapter.submitList(emptyList())
            com.ghm.personalgrowth.utils.UiStateViews.showEmpty(
                emptyRoot = binding.emptyTasksInclude.root,
                title = getString(R.string.state_empty_title),
                body = getString(R.string.plan_empty),
                actionLabel = getString(R.string.plan_add_task),
                onAction = { binding.addTaskButton.performClick() }
            )
            return
        }

        val shown = allTasks.filter { task ->
            onSelectedDay(task) && matchesFilter(categoryOf(task))
        }
        binding.taskCount.text = getString(
            R.string.plan_tasks_count,
            shown.count { it.isCompleted },
            shown.size
        )
        if (shown.isEmpty()) {
            binding.taskList.visibility = View.GONE
            taskAdapter.submitList(emptyList())
            com.ghm.personalgrowth.utils.UiStateViews.showEmpty(
                emptyRoot = binding.emptyTasksInclude.root,
                title = getString(R.string.state_empty_title),
                body = getString(R.string.plan_empty),
                actionLabel = getString(R.string.plan_add_task),
                onAction = { binding.addTaskButton.performClick() }
            )
            return
        }
        com.ghm.personalgrowth.utils.UiStateViews.hideAll(
            emptyRoot = binding.emptyTasksInclude.root,
            loadingRoot = null,
            errorRoot = null
        )
        binding.taskList.visibility = View.VISIBLE
        taskAdapter.submitList(shown)
    }

    private fun renderSummary() {
        if (allTasks.isEmpty()) {
            binding.streakValue.setText(R.string.plan_streak_sample)
            binding.streakCaption.setText(R.string.plan_streak_caption)
            binding.weeklyValue.setText(R.string.plan_weekly_sample)
            binding.weeklyCaption.setText(R.string.plan_weekly_caption)
            return
        }
        val streak = computeStreak()
        binding.streakValue.text = getString(R.string.plan_streak_value, streak)
        binding.streakCaption.setText(
            if (streak == 0) R.string.plan_streak_start else R.string.plan_streak_caption
        )
        binding.weeklyValue.text = getString(R.string.plan_weekly_value, computeWeekly())
    }

    private fun completedDayKeys(): List<String> {
        return allTasks.mapNotNull { task ->
            if (!task.isCompleted) null else task.selectedDate?.let { dayKey(it) }
        }
    }

    private fun computeStreak(): Int {
        val done = completedDayKeys().toSet()
        val cursor = Calendar.getInstance().apply { clearTime() }
        if (dayKey(cursor) !in done) cursor.add(Calendar.DAY_OF_YEAR, -1)
        var count = 0
        while (dayKey(cursor) in done) {
            count++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        return count
    }

    private fun computeWeekly(): Int {
        val keys = (0..6).map { offset ->
            dayKey((weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) })
        }.toSet()
        return completedDayKeys().filter { it in keys }.distinct().size
    }

    private fun showTaskMenu(anchor: View, task: Task) {
        PopupMenu(requireContext(), anchor).apply {
            menuInflater.inflate(R.menu.menu_plan_task, menu)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.planEdit -> {
                        openEdit(task)
                        true
                    }
                    R.id.planDelete -> {
                        confirmDelete(task)
                        true
                    }
                    else -> false
                }
            }
        }.show()
    }

    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.plan_delete_title)
            .setMessage(R.string.plan_delete_body)
            .setPositiveButton(R.string.plan_delete) { _, _ ->
                TaskReminders.cancel(requireContext().applicationContext, task.id, task.name)
                taskViewModel.deleteTask(task)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun pickDate() {
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                selectedDay.set(year, month, day)
                selectedDay.clearTime()
                weekStart = startOfWeek(selectedDay)
                renderWeek()
                renderTasks()
            },
            selectedDay.get(Calendar.YEAR),
            selectedDay.get(Calendar.MONTH),
            selectedDay.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun openCreate() {
        navigateToCreateTask()
    }

    private fun openEdit(task: Task) {
        navigateToCreateTask(Bundle().apply { putInt("task_id", task.id) })
    }

    private fun navigateToCreateTask(args: Bundle? = null) {
        val nav = Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
        if (nav.currentDestination?.id == R.id.todo_mainFragment) {
            nav.navigate(R.id.action_todo_mainFragment_to_createTask_Fragment, args)
        } else {
            nav.navigate(R.id.createTask_Fragment, args)
        }
    }

    private fun onSelectedDay(task: Task): Boolean {
        val date = task.selectedDate ?: return true
        return sameDay(Calendar.getInstance().apply {
            time = date
            clearTime()
        }, selectedDay)
    }

    private fun matchesFilter(category: String): Boolean {
        return when (filter) {
            "all" -> true
            "health" -> category == "health" || category == "nutrition"
            else -> category == filter
        }
    }

    private fun categoryOf(task: Task): String {
        val stored = task.category.lowercase(Locale.getDefault())
        return if (stored in setOf("health", "nutrition", "wellness", "habits", "productivity")) {
            stored
        } else {
            Task.CATEGORY_PRODUCTIVITY
        }
    }

    private fun timeLabel(task: Task): String {
        val start = task.startTime?.let { timeFormat.format(it) }
        val end = task.endTime?.let { timeFormat.format(it) }
        return when {
            start != null && end != null -> "$start – $end"
            start != null -> start
            else -> ""
        }
    }

    private fun styleFor(category: String): CatStyle {
        return when (category) {
            "health" -> CatStyle(R.string.plan_cat_health, PgColors.successDark, PgColors.successSoft, PgColors.successSoft, R.drawable.ic_splash_run)
            "nutrition" -> CatStyle(R.string.plan_cat_nutrition, PgColors.orangeDark, PgColors.amberSoft, PgColors.amberSoft, R.drawable.ic_onboarding_utensils)
            "wellness" -> CatStyle(R.string.plan_cat_wellness, PgColors.purpleDark, PgColors.purpleSoft, PgColors.purpleSoft, R.drawable.ic_onboarding_moon)
            "habits" -> CatStyle(R.string.plan_cat_habits, PgColors.roseDark, PgColors.roseSoft, PgColors.roseSoft, R.drawable.ic_goal_target)
            else -> CatStyle(R.string.plan_cat_productivity, PgColors.blueDark, PgColors.softBlue, PgColors.softBlue, R.drawable.ic_plan_laptop)
        }
    }

    private fun rounded(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(12).toFloat()
            setColor(color)
        }
    }

    private fun startOfWeek(day: Calendar): Calendar {
        val cal = (day.clone() as Calendar).apply { clearTime() }
        val delta = if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            -6
        } else {
            Calendar.MONDAY - cal.get(Calendar.DAY_OF_WEEK)
        }
        cal.add(Calendar.DAY_OF_YEAR, delta)
        return cal
    }

    private fun sameDay(first: Calendar, second: Calendar): Boolean {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
            first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
    }

    private fun dayKey(date: Date): String {
        return dayKey(Calendar.getInstance().apply { time = date })
    }

    private fun dayKey(calendar: Calendar): String {
        return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun Calendar.clearTime() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private data class Chip(
        val key: String,
        val root: LinearLayout,
        val icon: ImageView,
        val label: TextView,
        val accent: Int
    )

    private data class CatStyle(
        val label: Int,
        val foreground: Int,
        val pill: Int,
        val iconBg: Int,
        val icon: Int
    )
}
