package com.ghm.personalgrowth.Fragment

import android.app.TimePickerDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.Navigation
import androidx.navigation.fragment.findNavController
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.Database.Task
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.FragmentTimetableMainBinding
import com.ghm.personalgrowth.ui.PgColors
import com.ghm.personalgrowth.utils.TaskReminders
import com.ghm.personalgrowth.utils.TaskSchedulingRules
import com.ghm.personalgrowth.utils.TimetableReminders
import com.ghm.personalgrowth.utils.TimetableRoomStore
import com.ghm.personalgrowth.utils.TimetableWeeks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class Timetable_mainFragment : Fragment() {

    private var _binding: FragmentTimetableMainBinding? = null
    private val binding get() = _binding!!
    private val selected: Calendar = Calendar.getInstance().apply { clearTime(this) }
    private var weekStart: Calendar = startOfWeek(selected)
    private var mode = MODE_WEEK
    private var filter = "all"
    private var cachedEvents: List<Slot> = emptyList()
    private var cachedTasks: List<Task> = emptyList()
    /** Extra overnight rows after midnight: 0 = hide, 5 = show through 4 AM. */
    private var extraLateHours = 0
    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val titleFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTimetableMainBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        weekStart = startOfWeek(selected)
        extraLateHours = TimetableRoomStore.loadExtraLateHours(requireContext())
        val embedded = parentFragment is PlanHubFragment
        binding.backButton.visibility = if (embedded) View.GONE else View.VISIBLE
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.chipDay.setOnClickListener { mode = MODE_DAY; render() }
        binding.chipWeek.setOnClickListener { mode = MODE_WEEK; render() }
        binding.chipMonth.setOnClickListener { mode = MODE_MONTH; render() }
        binding.calendarButton.setOnClickListener { mode = MODE_MONTH; render() }
        binding.weekPrev.setOnClickListener { shiftWeek(-7) }
        binding.weekNext.setOnClickListener { shiftWeek(7) }
        binding.addEventButton.setOnClickListener { showEventEditor(null) }
        binding.summaryDetails.setOnClickListener { scrollTo(binding.eventLane) }
        binding.upcomingSeeAll.setOnClickListener { showUpcoming() }
        binding.timelineExpand.setOnClickListener { onExpandHoursClicked() }
        binding.timelineExpand.setOnLongClickListener {
            showHoursMenu()
            true
        }
        reloadEvents()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) reloadEvents()
    }

    private fun reloadEvents() {
        val app = requireActivity().application as MyApp
        val dao = app.timetableDatabase.timeTableDao()
        viewLifecycleOwner.lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                TimetableRoomStore.ensureMigrated(requireContext(), dao)
                cachedEvents = TimetableRoomStore.load(dao).map { it.toUiSlot() }
                cachedTasks = app.taskDatabase.taskDao().getAllTasks()
            }
            if (_binding != null) {
                expandForEvents(eventsFor(dayKey(selected)))
                render()
            }
        }
    }

    private fun render() {
        val current = _binding ?: return
        styleMode()
        current.weekLabel.text = weekRangeLabel()
        current.dayTitle.text = titleFormat.format(selected.time)
        current.weekScroller.visibility = if (mode == MODE_WEEK) View.VISIBLE else View.GONE
        current.monthGrid.visibility = if (mode == MODE_MONTH) View.VISIBLE else View.GONE
        if (mode == MODE_WEEK) bindWeek()
        if (mode == MODE_MONTH) bindMonth()
        bindFilters()
        val events = eventsFor(dayKey(selected)).filter { filter == "all" || it.category == filter }
        expandForEvents(events)
        bindTimeline(events)
        bindExpandControl()
        bindSummary(events)
        bindUpcoming()
    }

    private fun styleMode() {
        styleChip(binding.chipDay, mode == MODE_DAY)
        styleChip(binding.chipWeek, mode == MODE_WEEK)
        styleChip(binding.chipMonth, mode == MODE_MONTH)
    }

    private fun styleChip(chip: TextView, selectedChip: Boolean) {
        chip.setBackgroundResource(if (selectedChip) R.drawable.bg_home_view_progress else 0)
        chip.setTextColor(if (selectedChip) PgColors.surface else PgColors.navy)
    }

    private fun bindWeek() {
        val row = binding.weekStrip
        row.removeAllViews()
        val labels = resources.getStringArray(R.array.workout_days)
        val cursor = weekStart.clone() as Calendar
        repeat(7) { index ->
            val day = cursor.clone() as Calendar
            val selectedDay = sameDay(day, selected)
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(dp(52), dp(78)).apply { marginEnd = dp(6) }
                background = dayBackground(selectedDay)
                setOnClickListener {
                    selected.timeInMillis = day.timeInMillis
                    render()
                }
            }
            card.addView(TextView(requireContext()).apply {
                text = labels.getOrElse(index) { "" }
                setTextColor(if (selectedDay) PgColors.softBlue else PgColors.muted)
                textSize = 11f
            })
            card.addView(TextView(requireContext()).apply {
                text = day.get(Calendar.DAY_OF_MONTH).toString()
                setTextColor(if (selectedDay) PgColors.surface else PgColors.navy)
                textSize = 18f
                setTypeface(typeface, Typeface.BOLD)
            })
            val dots = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            eventsFor(dayKey(day)).take(3).forEach { event ->
                dots.addView(View(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(5), dp(5)).apply { marginStart = dp(2) }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(if (selectedDay) PgColors.surface else eventColor(event.colorIndex).accent)
                    }
                })
            }
            card.addView(dots)
            row.addView(card)
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun bindMonth() {
        val grid = binding.monthGrid
        grid.removeAllViews()
        val month = selected.clone() as Calendar
        month.set(Calendar.DAY_OF_MONTH, 1)
        clearTime(month)
        val offset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val days = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        var row = newMonthRow()
        repeat(offset) { row.addView(monthCell("") {}) }
        for (day in 1..days) {
            if (row.childCount == 7) {
                grid.addView(row)
                row = newMonthRow()
            }
            val date = month.clone() as Calendar
            date.set(Calendar.DAY_OF_MONTH, day)
            val chosen = sameDay(date, selected)
            row.addView(monthCell(day.toString(), chosen) {
                selected.timeInMillis = date.timeInMillis
                mode = MODE_DAY
                weekStart = startOfWeek(selected)
                render()
            })
        }
        while (row.childCount in 1..6) row.addView(monthCell("") {})
        if (row.childCount > 0) grid.addView(row)
    }

    private fun newMonthRow(): LinearLayout {
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun monthCell(label: String, chosen: Boolean = false, onClick: () -> Unit): TextView {
        return TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(36), 1f)
            gravity = Gravity.CENTER
            text = label
            textSize = 13f
            setTextColor(if (chosen) PgColors.surface else PgColors.navy)
            if (chosen) {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(PgColors.blue)
                }
            }
            setOnClickListener { if (label.isNotEmpty()) onClick() }
        }
    }

    private fun bindFilters() {
        val row = binding.filterRow
        row.removeAllViews()
        filters().forEach { (key, label) ->
            val on = filter == key
            row.addView(TextView(requireContext()).apply {
                text = label
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (on) PgColors.surface else PgColors.navy)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(if (on) PgColors.blue else PgColors.surface)
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(6) }
                setOnClickListener {
                    filter = key
                    render()
                }
            })
        }
    }

    private fun visibleHours(): List<Int> {
        val base = (START_HOUR until 24).toList()
        val late = (0 until extraLateHours).toList()
        return base + late
    }

    private fun hourIndex(hourOfDay: Int): Int {
        val hours = visibleHours()
        val index = hours.indexOf(hourOfDay)
        return if (index >= 0) index else 0
    }

    private fun minuteToTopPx(minuteOfDay: Int): Int {
        val clamped = minuteOfDay.coerceIn(0, 24 * 60 - 1)
        val hour = clamped / 60
        val minute = clamped % 60
        val index = hourIndex(hour)
        return ((index + minute / 60f) * dp(HOUR_PX)).toInt()
    }

    private fun bindTimeline(events: List<Slot>) {
        val rail = binding.hourRail
        val lane = binding.eventLane
        rail.removeAllViews()
        lane.removeAllViews()
        val hours = visibleHours()
        val laneHeight = dp(HOUR_PX * hours.size)
        lane.layoutParams = lane.layoutParams.apply { height = laneHeight }
        hours.forEach { hour ->
            rail.addView(TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(HOUR_PX))
                text = hourLabel(hour * 60)
                setTextColor(PgColors.muted)
                textSize = 10f
            })
        }
        if (events.isEmpty()) {
            lane.addView(TextView(requireContext()).apply {
                text = getString(R.string.timetable_empty)
                setTextColor(PgColors.muted)
                setPadding(dp(8), dp(12), 0, 0)
            })
            return
        }
        events.sortedBy { timelineSortKey(it.start) }.forEach { event ->
            val top = minuteToTopPx(event.start)
            val bottom = minuteToTopPx(event.end.coerceAtLeast(event.start + 15))
            val cardHeight = (bottom - top).coerceAtLeast(dp(44))
            val colors = eventColor(event.colorIndex)
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(6), dp(8), dp(6))
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat()
                    setColor(colors.soft)
                    setStroke(dp(2), colors.accent)
                }
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    cardHeight
                ).apply {
                    topMargin = top
                    marginEnd = dp(4)
                }
            }
            card.addView(ImageView(requireContext()).apply {
                setImageResource(categoryIcon(event.category))
                imageTintList = android.content.res.ColorStateList.valueOf(colors.accent)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
            })
            val copy = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(8)
                }
            }
            copy.addView(TextView(requireContext()).apply {
                text = event.title
                setTextColor(PgColors.navy)
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                maxLines = 1
            })
            val time = "${hourLabel(event.start)} – ${hourLabel(event.end)}"
            val weekly = if (event.repeatsWeekly) " · ${getString(R.string.timetable_weekly)}" else ""
            val taskTag = if (event.linkedTaskId > 0) " · ${getString(R.string.plan_task_on_schedule)}" else ""
            val remind = if (event.notificationsEnabled) {
                " · ${getString(R.string.timetable_reminder_on)}"
            } else {
                ""
            }
            val detail = if (event.note.isBlank()) {
                "$time$weekly$taskTag$remind"
            } else {
                "$time$weekly$taskTag$remind\n${event.note}"
            }
            copy.addView(TextView(requireContext()).apply {
                text = detail
                setTextColor(PgColors.text)
                textSize = 11f
            })
            val mark = TextView(requireContext()).apply {
                text = if (event.done) "✓" else "⋮"
                gravity = Gravity.CENTER
                setTextColor(if (event.done) PgColors.successDark else PgColors.muted)
                textSize = 16f
                setPadding(dp(8), dp(4), dp(4), dp(4))
                setOnClickListener { showEventActions(it, event) }
            }
            card.addView(copy)
            card.addView(mark)
            card.setOnClickListener {
                if (event.linkedTaskId > 0) openLinkedTask(event.linkedTaskId) else showEventEditor(event)
            }
            card.setOnLongClickListener {
                showEventActions(mark, event)
                true
            }
            lane.addView(card)
        }
    }

    private fun bindExpandControl() {
        val control = binding.timelineExpand
        control.visibility = View.VISIBLE
        control.text = when {
            extraLateHours <= 0 -> getString(R.string.timetable_show_late_hours)
            extraLateHours < MAX_LATE_HOURS -> getString(R.string.timetable_add_late_hour)
            else -> getString(R.string.timetable_show_less_hours)
        }
    }

    private fun onExpandHoursClicked() {
        extraLateHours = when {
            extraLateHours <= 0 -> 2
            extraLateHours < MAX_LATE_HOURS -> (extraLateHours + 1).coerceAtMost(MAX_LATE_HOURS)
            else -> 0
        }
        TimetableRoomStore.saveExtraLateHours(requireContext(), extraLateHours)
        render()
    }

    private fun showHoursMenu() {
        val options = arrayOf(
            getString(R.string.timetable_show_late_hours),
            getString(R.string.timetable_add_late_hour),
            getString(R.string.timetable_show_until_4am),
            getString(R.string.timetable_show_less_hours),
            getString(R.string.timetable_hours_hint)
        )
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.timetable_title)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> extraLateHours = 2
                    1 -> extraLateHours = (extraLateHours + 1).coerceAtMost(MAX_LATE_HOURS).coerceAtLeast(1)
                    2 -> extraLateHours = MAX_LATE_HOURS
                    3 -> extraLateHours = 0
                    else -> return@setItems
                }
                TimetableRoomStore.saveExtraLateHours(requireContext(), extraLateHours)
                render()
            }
            .show()
    }

    private fun expandForEvents(events: List<Slot>) {
        val needed = events.maxOfOrNull { slot ->
            maxOf(lateHoursNeeded(slot.start), lateHoursNeeded(slot.end))
        } ?: 0
        if (needed > extraLateHours) {
            extraLateHours = needed.coerceAtMost(MAX_LATE_HOURS)
            TimetableRoomStore.saveExtraLateHours(requireContext(), extraLateHours)
        }
    }

    private fun lateHoursNeeded(minuteOfDay: Int): Int {
        val hour = ((minuteOfDay / 60) % 24 + 24) % 24
        return if (hour < START_HOUR) hour + 1 else 0
    }

    private fun timelineSortKey(minuteOfDay: Int): Int {
        val hour = ((minuteOfDay / 60) % 24 + 24) % 24
        val minute = minuteOfDay % 60
        return if (hour < START_HOUR) {
            (24 - START_HOUR + hour) * 60 + minute
        } else {
            (hour - START_HOUR) * 60 + minute
        }
    }

    private fun bindSummary(events: List<Slot>) {
        val done = events.count { it.done }
        val total = events.size.coerceAtLeast(1)
        binding.summaryCount.text = getString(R.string.timetable_done_count, done, events.size)
        binding.summaryRing.setProgress(
            if (events.isEmpty()) 0f else done / total.toFloat(),
            PgColors.blue,
            PgColors.soft
        )
        val counts = binding.summaryCounts
        counts.removeAllViews()
        if (events.isEmpty()) {
            counts.addView(TextView(requireContext()).apply {
                text = getString(R.string.timetable_empty)
                setTextColor(PgColors.muted)
                textSize = 12f
            })
            return
        }
        listOf("study", "fitness", "personal", "nutrition", "wellness").forEach { key ->
            val count = events.count { it.category == key }
            if (count == 0) return@forEach
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(2), 0, dp(2))
            }
            row.addView(TextView(requireContext()).apply {
                text = count.toString()
                setTextColor(PgColors.navy)
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
            })
            row.addView(TextView(requireContext()).apply {
                text = "  ${categoryName(key)}"
                setTextColor(PgColors.text)
                textSize = 12f
            })
            counts.addView(row)
        }
    }

    private fun bindUpcoming() {
        val list = binding.upcomingList
        list.removeAllViews()
        val items = upcoming().take(4)
        if (items.isEmpty()) {
            list.addView(TextView(requireContext()).apply {
                text = getString(R.string.timetable_empty)
                setTextColor(PgColors.muted)
                textSize = 12f
            })
            return
        }
        items.forEach { item ->
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(4), 0, dp(4))
            }
            row.addView(TextView(requireContext()).apply {
                text = item.title
                setTextColor(PgColors.navy)
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
            })
            row.addView(TextView(requireContext()).apply {
                text = item.whenLabel
                setTextColor(PgColors.muted)
                textSize = 11f
            })
            list.addView(row)
        }
    }

    private fun showEventActions(anchor: View, event: Slot) {
        PopupMenu(requireContext(), anchor).apply {
            if (event.linkedTaskId > 0) {
                menu.add(0, 1, 0, R.string.plan_edit)
                menu.add(0, 2, 1, if (event.done) R.string.timetable_mark_undone else R.string.timetable_mark_done)
                menu.add(0, 3, 2, R.string.plan_unschedule)
            } else {
                menu.add(0, 1, 0, R.string.plan_edit)
                menu.add(0, 2, 1, if (event.done) R.string.timetable_mark_undone else R.string.timetable_mark_done)
                menu.add(0, 3, 2, R.string.plan_delete)
            }
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    1 -> if (event.linkedTaskId > 0) openLinkedTask(event.linkedTaskId) else showEventEditor(event)
                    2 -> toggle(event)
                    3 -> confirmDelete(event)
                }
                true
            }
            show()
        }
    }

    private fun openLinkedTask(taskId: Int) {
        val nav = Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
        nav.navigate(R.id.createTask_Fragment, Bundle().apply { putInt("task_id", taskId) })
    }

    private fun showEventEditor(existing: Slot?) {
        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val name = EditText(requireContext()).apply {
            hint = getString(R.string.timetable_name)
            setText(existing?.title.orEmpty())
        }
        val note = EditText(requireContext()).apply {
            hint = getString(R.string.timetable_note)
            setText(existing?.note.orEmpty())
        }
        var start = existing?.start ?: (9 * 60)
        var end = existing?.end ?: (10 * 60)
        var category = existing?.category ?: "study"
        var colorIndex = existing?.colorIndex ?: 0
        var repeatsWeekly = existing?.repeatsWeekly ?: true
        var notificationsEnabled = existing?.notificationsEnabled ?: false
        val weekday = selected.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault())
        val repeatBox = CheckBox(requireContext()).apply {
            text = getString(R.string.timetable_repeat_weekly, weekday)
            isChecked = repeatsWeekly
            setTextColor(PgColors.navy)
            setPadding(0, dp(8), 0, 0)
            setOnCheckedChangeListener { _, checked -> repeatsWeekly = checked }
        }
        val repeatHint = TextView(requireContext()).apply {
            text = getString(R.string.timetable_repeat_hint)
            setTextColor(PgColors.muted)
            textSize = 12f
            setPadding(0, 0, 0, dp(8))
        }
        val remindBox = CheckBox(requireContext()).apply {
            text = getString(R.string.timetable_remind_start)
            isChecked = notificationsEnabled
            setTextColor(PgColors.navy)
            setPadding(0, dp(4), 0, 0)
            setOnCheckedChangeListener { _, checked -> notificationsEnabled = checked }
        }
        val remindHint = TextView(requireContext()).apply {
            text = getString(R.string.timetable_remind_hint)
            setTextColor(PgColors.muted)
            textSize = 12f
            setPadding(0, 0, 0, dp(8))
        }
        val startLabel = TextView(requireContext()).apply {
            setTextColor(PgColors.navy)
            textSize = 14f
            setPadding(0, dp(10), 0, dp(4))
        }
        val endLabel = TextView(requireContext()).apply {
            setTextColor(PgColors.navy)
            textSize = 14f
            setPadding(0, dp(4), 0, dp(8))
        }
        fun refreshTimes() {
            startLabel.text = "${getString(R.string.timetable_start_time)}: ${hourLabel(start)}"
            endLabel.text = "${getString(R.string.timetable_end_time)}: ${hourLabel(end)}"
        }
        refreshTimes()
        startLabel.setOnClickListener {
            pickTime(start) {
                start = it
                if (end <= start && !(start >= 22 * 60 && end < START_HOUR * 60)) {
                    end = (start + 60).coerceAtMost(24 * 60 - 1)
                }
                refreshTimes()
            }
        }
        endLabel.setOnClickListener {
            pickTime(end) {
                end = it
                refreshTimes()
            }
        }

        val categoryTitle = TextView(requireContext()).apply {
            text = getString(R.string.timetable_category)
            setTextColor(PgColors.muted)
            textSize = 12f
            setPadding(0, dp(4), 0, dp(4))
        }
        val categories = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
        val categoryViews = mutableListOf<TextView>()
        fun styleCategories() {
            categoryViews.forEach { chip ->
                val key = chip.tag as String
                val on = key == category
                chip.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (on) categoryAccent(key) else PgColors.soft)
                    if (on) setStroke(dp(2), PgColors.navy)
                }
            }
        }
        listOf("study", "fitness", "nutrition", "wellness", "personal").forEach { key ->
            val chip = TextView(requireContext()).apply {
                text = categoryName(key).take(1)
                gravity = Gravity.CENTER
                textSize = 12f
                setTextColor(PgColors.navy)
                tag = key
                layoutParams = LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginEnd = dp(6) }
                setOnClickListener {
                    category = key
                    styleCategories()
                }
            }
            categoryViews.add(chip)
            categories.addView(chip)
        }
        styleCategories()

        val colorTitle = TextView(requireContext()).apply {
            text = getString(R.string.timetable_color)
            setTextColor(PgColors.muted)
            textSize = 12f
            setPadding(0, dp(10), 0, dp(4))
        }
        val colorsRow = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
        val colorViews = mutableListOf<View>()
        fun styleColors() {
            colorViews.forEachIndexed { index, view ->
                val on = index == colorIndex
                view.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(eventColor(index).accent)
                    if (on) setStroke(dp(3), PgColors.navy)
                }
            }
        }
        EVENT_COLOR_COUNT.forEach { index ->
            val swatch = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(8) }
                setOnClickListener {
                    colorIndex = index
                    styleColors()
                }
            }
            colorViews.add(swatch)
            colorsRow.addView(swatch)
        }
        styleColors()

        box.addView(name)
        box.addView(note)
        box.addView(startLabel)
        box.addView(endLabel)
        box.addView(repeatBox)
        box.addView(repeatHint)
        box.addView(remindBox)
        box.addView(remindHint)
        box.addView(categoryTitle)
        box.addView(categories)
        box.addView(colorTitle)
        box.addView(colorsRow)

        AlertDialog.Builder(requireContext())
            .setTitle(if (existing == null) R.string.timetable_add else R.string.timetable_edit)
            .setView(box)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val title = name.text.toString().trim()
                if (title.isEmpty()) return@setPositiveButton
                val stored = loadStored().toMutableList()
                val updated = Slot(
                    id = existing?.id ?: 0L,
                    title = title,
                    start = start,
                    end = end.let { if (it == start) start + 15 else it },
                    category = category,
                    note = note.text.toString().trim(),
                    done = if (repeatsWeekly) false else existing?.done ?: false,
                    dayKey = if (repeatsWeekly) existing?.dayKey ?: dayKey(selected) else dayKey(selected),
                    colorIndex = colorIndex,
                    repeatsWeekly = repeatsWeekly,
                    doneOn = if (repeatsWeekly) existing?.doneOn.orEmpty() else "",
                    notificationsEnabled = notificationsEnabled
                )
                if (existing == null) {
                    stored.add(updated)
                    Toast.makeText(requireContext(), R.string.timetable_saved, Toast.LENGTH_SHORT).show()
                } else {
                    val index = stored.indexOfFirst { it.matches(existing) }
                    if (index >= 0) stored[index] = updated else stored.add(updated)
                    Toast.makeText(requireContext(), R.string.timetable_updated, Toast.LENGTH_SHORT).show()
                }
                expandForEvents(listOf(updated))
                save(stored)
                render()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun toggle(event: Slot) {
        if (event.linkedTaskId > 0) {
            val task = cachedTasks.firstOrNull { it.id == event.linkedTaskId } ?: return
            val updated = task.copy(isCompleted = !task.isCompleted)
            viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                (requireActivity().application as MyApp).taskDatabase.taskDao().updateTask(updated)
                TaskReminders.sync(requireContext().applicationContext, updated, task.name)
                withContext(Dispatchers.Main) {
                    cachedTasks = cachedTasks.map { if (it.id == updated.id) updated else it }
                    render()
                }
            }
            return
        }
        val viewed = dayKey(selected)
        val stored = loadStored().toMutableList()
        val index = stored.indexOfFirst { it.matches(event) }
        if (index < 0) return
        val current = stored[index]
        stored[index] = if (current.repeatsWeekly) {
            current.copy(doneOn = if (current.doneOn == viewed) "" else viewed)
        } else {
            current.copy(done = !current.done)
        }
        save(stored)
        render()
    }

    private fun confirmDelete(event: Slot) {
        if (event.linkedTaskId > 0) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.plan_unschedule)
                .setMessage(R.string.plan_unschedule)
                .setPositiveButton(R.string.plan_unschedule) { _, _ ->
                    val task = cachedTasks.firstOrNull { it.id == event.linkedTaskId } ?: return@setPositiveButton
                    val updated = task.copy(onTimetable = false)
                    viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                        (requireActivity().application as MyApp).taskDatabase.taskDao().updateTask(updated)
                        TaskReminders.sync(requireContext().applicationContext, updated, task.name)
                        withContext(Dispatchers.Main) {
                            cachedTasks = cachedTasks.map { if (it.id == updated.id) updated else it }
                            render()
                            Toast.makeText(requireContext(), R.string.plan_unscheduled_toast, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
            return
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.timetable_delete_title)
            .setMessage(
                if (event.repeatsWeekly) R.string.timetable_delete_weekly else R.string.timetable_delete_body
            )
            .setPositiveButton(R.string.plan_delete) { _, _ ->
                save(loadStored().filterNot { it.matches(event) })
                render()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showUpcoming() {
        val lines = upcoming().map { "${it.title}\n${it.whenLabel}" }.toTypedArray()
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.timetable_upcoming)
            .setItems(if (lines.isEmpty()) arrayOf(getString(R.string.timetable_empty)) else lines, null)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun upcoming(): List<Upcoming> {
        val today = dayKey(Calendar.getInstance().apply { clearTime(this) })
        val now = Calendar.getInstance()
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val fromEvents = loadStored().mapNotNull { slot ->
            val next = TimetableWeeks.nextOccurrenceKey(
                repeatsWeekly = slot.repeatsWeekly,
                anchorDayKey = slot.dayKey,
                startMinute = slot.start,
                todayKey = today,
                nowMinute = minute
            ) ?: return@mapNotNull null
            next to Upcoming(slot.title, "${shortDay(next)}, ${hourLabel(slot.start)}")
        }
        val fromTasks = cachedTasks.mapNotNull { task ->
            if (!TaskSchedulingRules.isScheduled(task) || task.isCompleted) return@mapNotNull null
            val day = TaskSchedulingRules.dayKey(task.selectedDate!!)
            val start = TaskSchedulingRules.minutesOf(task.startTime) ?: return@mapNotNull null
            val laterToday = day == today && start >= minute
            if (day > today || laterToday) {
                day to Upcoming(task.name, "${shortDay(day)}, ${hourLabel(start)}")
            } else {
                null
            }
        }
        return (fromEvents + fromTasks)
            .sortedWith(compareBy({ it.first }, { it.second.title }))
            .map { it.second }
    }

    private fun eventsFor(key: String): List<Slot> {
        val routine = loadStored().filter { slot ->
            TimetableWeeks.occursOn(slot.repeatsWeekly, slot.dayKey, key)
        }.map { slot ->
            if (slot.repeatsWeekly) slot.copy(done = slot.doneOn == key) else slot
        }
        val linked = cachedTasks.mapNotNull { task ->
            if (!TaskSchedulingRules.isScheduled(task)) return@mapNotNull null
            if (TaskSchedulingRules.dayKey(task.selectedDate!!) != key) return@mapNotNull null
            val start = TaskSchedulingRules.minutesOf(task.startTime) ?: return@mapNotNull null
            val end = TaskSchedulingRules.minutesOf(task.endTime) ?: return@mapNotNull null
            Slot(
                id = 0L,
                title = task.name,
                start = start,
                end = end,
                category = mapTaskCategory(task.category),
                note = task.description,
                done = task.isCompleted,
                dayKey = key,
                colorIndex = 5,
                linkedTaskId = task.id
            )
        }
        return (routine + linked).sortedBy { it.start }
    }

    private fun mapTaskCategory(category: String): String {
        return when (category.lowercase(Locale.getDefault())) {
            Task.CATEGORY_HEALTH -> "fitness"
            Task.CATEGORY_NUTRITION -> "nutrition"
            Task.CATEGORY_WELLNESS -> "wellness"
            Task.CATEGORY_HABITS -> "personal"
            else -> "study"
        }
    }

    private fun loadStored(): List<Slot> = cachedEvents.filter { it.linkedTaskId == 0 }

    private fun save(events: List<Slot>) {
        val routineOnly = events.filter { it.linkedTaskId == 0 }
        val previousIds = cachedEvents.map { it.id }.filter { it > 0L }
        cachedEvents = routineOnly
        val appContext = requireContext().applicationContext
        val dao = (requireActivity().application as MyApp).timetableDatabase.timeTableDao()
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            TimetableRoomStore.save(
                dao,
                routineOnly.map { it.toStoreSlot() }
            )
            val reloaded = TimetableRoomStore.load(dao)
            TimetableReminders.resync(appContext, previousIds, reloaded)
            withContext(Dispatchers.Main) {
                if (!isAdded) return@withContext
                cachedEvents = reloaded.map { it.toUiSlot() }
            }
        }
    }

    private fun Slot.toStoreSlot(): TimetableRoomStore.Slot {
        return TimetableRoomStore.Slot(
            id = id,
            title = title,
            start = start,
            end = end,
            category = category,
            note = note,
            done = done,
            dayKey = dayKey,
            colorIndex = colorIndex,
            repeatsWeekly = repeatsWeekly,
            doneOn = doneOn,
            notificationsEnabled = notificationsEnabled
        )
    }

    private fun TimetableRoomStore.Slot.toUiSlot(): Slot {
        return Slot(
            id = id,
            title = title,
            start = start,
            end = end,
            category = category,
            note = note,
            done = done,
            dayKey = dayKey,
            colorIndex = colorIndex,
            repeatsWeekly = repeatsWeekly,
            doneOn = doneOn,
            notificationsEnabled = notificationsEnabled
        )
    }

    private fun shiftWeek(days: Int) {
        weekStart.add(Calendar.DAY_OF_YEAR, days)
        selected.timeInMillis = weekStart.timeInMillis
        render()
    }

    private fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(requireContext(), { _, hour, minute ->
            onPicked(hour * 60 + minute)
        }, current / 60, current % 60, false).show()
    }

    private fun hourLabel(minutes: Int): String {
        val hour24 = ((minutes / 60) % 24 + 24) % 24
        val minute = ((minutes % 60) + 60) % 60
        val marker = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, marker)
    }

    private fun weekRangeLabel(): String {
        val end = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
        val month = SimpleDateFormat("MMM", Locale.US)
        val year = weekStart.get(Calendar.YEAR)
        return if (weekStart.get(Calendar.MONTH) == end.get(Calendar.MONTH)) {
            "${month.format(weekStart.time)} ${weekStart.get(Calendar.DAY_OF_MONTH)} - ${end.get(Calendar.DAY_OF_MONTH)}, $year"
        } else {
            "${month.format(weekStart.time)} ${weekStart.get(Calendar.DAY_OF_MONTH)} - ${month.format(end.time)} ${end.get(Calendar.DAY_OF_MONTH)}, $year"
        }
    }

    private fun shortDay(key: String): String {
        val parsed = dayKeyFormat.parse(key) ?: return key
        return SimpleDateFormat("EEE, d MMM", Locale.US).format(parsed)
    }

    private fun dayKey(day: Calendar): String = dayKeyFormat.format(day.time)

    private fun sameDay(left: Calendar, right: Calendar): Boolean = dayKey(left) == dayKey(right)

    private fun startOfWeek(day: Calendar): Calendar {
        val copy = day.clone() as Calendar
        clearTime(copy)
        copy.add(Calendar.DAY_OF_YEAR, -((copy.get(Calendar.DAY_OF_WEEK) + 5) % 7))
        return copy
    }

    private fun clearTime(day: Calendar) {
        day.set(Calendar.HOUR_OF_DAY, 0)
        day.set(Calendar.MINUTE, 0)
        day.set(Calendar.SECOND, 0)
        day.set(Calendar.MILLISECOND, 0)
    }

    private fun dayBackground(selectedDay: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            setColor(if (selectedDay) PgColors.blue else PgColors.surface)
        }
    }

    private fun filters(): List<Pair<String, String>> {
        return listOf(
            "all" to getString(R.string.timetable_all),
            "study" to getString(R.string.timetable_study),
            "fitness" to getString(R.string.timetable_fitness),
            "nutrition" to getString(R.string.timetable_nutrition),
            "wellness" to getString(R.string.timetable_wellness),
            "personal" to getString(R.string.timetable_personal)
        )
    }

    private fun categoryName(key: String): String {
        return filters().firstOrNull { it.first == key }?.second ?: key
    }

    private fun categoryAccent(key: String): Int {
        return when (key) {
            "fitness" -> PgColors.success
            "nutrition" -> PgColors.amber
            "wellness" -> PgColors.purple
            "personal" -> PgColors.pink
            else -> PgColors.sky
        }
    }

    private fun eventColor(index: Int): EventTone {
        return EVENT_COLORS[index.coerceIn(0, EVENT_COLORS.lastIndex)]
    }

    private fun categoryIcon(key: String): Int {
        return when (key) {
            "fitness" -> R.drawable.ic_onboarding_dumbbell
            "nutrition" -> R.drawable.ic_onboarding_utensils
            "wellness" -> R.drawable.ic_onboarding_moon
            "personal" -> R.drawable.ic_onboarding_person
            else -> R.drawable.ic_plan_laptop
        }
    }

    private fun scrollTo(target: View) {
        val content = binding.timetableScroll.getChildAt(0)
        var y = 0
        var view: View? = target
        while (view != null && view != content) {
            y += view.top
            view = view.parent as? View
        }
        binding.timetableScroll.smoothScrollTo(0, y)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private data class Slot(
        val id: Long,
        val title: String,
        val start: Int,
        val end: Int,
        val category: String,
        val note: String,
        val done: Boolean,
        val dayKey: String,
        val colorIndex: Int,
        val repeatsWeekly: Boolean = false,
        val doneOn: String = "",
        val notificationsEnabled: Boolean = false,
        val linkedTaskId: Int = 0
    ) {
        fun matches(other: Slot): Boolean {
            if (linkedTaskId > 0 || other.linkedTaskId > 0) {
                return linkedTaskId != 0 && linkedTaskId == other.linkedTaskId
            }
            return if (id != 0L && other.id != 0L) id == other.id
            else title == other.title && start == other.start && dayKey == other.dayKey && category == other.category
        }
    }

    private data class Upcoming(val title: String, val whenLabel: String)
    private data class EventTone(val soft: Int, val accent: Int)

    companion object {
        private const val MODE_DAY = 0
        private const val MODE_WEEK = 1
        private const val MODE_MONTH = 2
        private const val START_HOUR = 5
        private const val MAX_LATE_HOURS = 5
        private const val HOUR_PX = 52
        private val EVENT_COLOR_COUNT = 0 until 7
        private val EVENT_COLORS = listOf(
            EventTone(PgColors.softBlue, PgColors.sky),
            EventTone(PgColors.successSoft, PgColors.success),
            EventTone(PgColors.amberSoft, PgColors.amber),
            EventTone(PgColors.purpleSoft, PgColors.purple),
            EventTone(PgColors.roseSoft, PgColors.rose),
            EventTone(PgColors.peachSoft, PgColors.orange),
            EventTone(0xFFEEF2FF.toInt(), PgColors.indigo)
        )
    }
}
