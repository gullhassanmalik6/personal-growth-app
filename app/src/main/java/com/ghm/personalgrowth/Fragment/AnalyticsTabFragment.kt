package com.ghm.personalgrowth.Fragment

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.Navigation
import com.ghm.personalgrowth.Database.MyApp
import com.ghm.personalgrowth.R
import com.ghm.personalgrowth.databinding.TabAnalyticsBinding
import com.ghm.personalgrowth.viewmodel.FitnessViewModel
import com.ghm.personalgrowth.viewmodel.FitnessViewModelFactory
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AnalyticsTabFragment : Fragment() {
    
    private var _binding: TabAnalyticsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: FitnessViewModel
    private lateinit var fitnessDatabase: com.ghm.personalgrowth.Database.FitnessDatabase
    private var currentView = "week" // week, month, year
    private val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = TabAnalyticsBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        fitnessDatabase = (requireActivity().application as MyApp).fitnessDatabase
        val factory = FitnessViewModelFactory(fitnessDatabase)
        viewModel = ViewModelProvider(this, factory)[FitnessViewModel::class.java]
        
        setupCharts()
        setupClickListeners()
        observeViewModel()
        loadAnalytics()
    }
    
    private fun setupCharts() {
        // Setup BMI Line Chart
        binding.chartBmi.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setDrawGridBackground(false)
            setScaleEnabled(true)
            setPinchZoom(true)
            axisRight.isEnabled = false
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            legend.isEnabled = true
        }
        
        // Setup Nutrition Bar Chart
        binding.chartNutrition.apply {
            description.isEnabled = false
            setDrawGridBackground(false)
            setTouchEnabled(true)
            axisRight.isEnabled = false
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            legend.isEnabled = true
        }
        
        // Setup Sleep Line Chart
        binding.chartSleep.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setDrawGridBackground(false)
            axisRight.isEnabled = false
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            legend.isEnabled = false
        }
    }
    
    private fun setupClickListeners() {
        binding.btnWeekView.setOnClickListener {
            switchView("week")
        }
        
        binding.btnMonthView.setOnClickListener {
            switchView("month")
        }
        
        binding.btnYearView.setOnClickListener {
            switchView("year")
        }
        
        binding.btnGetAiCoach.setOnClickListener {
            try {
                // Navigate from activity's NavHostFragment for nested fragments
                val navController = Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                navController.navigate(R.id.action_fitnessDashboardFragment_to_aiCoachFragment)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(requireContext(), "Navigation error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun switchView(view: String) {
        currentView = view
        
        // Update button styles
        val primaryColor = android.graphics.Color.parseColor("#0077FF")
        val grayColor = resources.getColor(android.R.color.darker_gray, null)
        val whiteColor = resources.getColor(android.R.color.white, null)
        
        binding.btnWeekView.setTextColor(if (view == "week") whiteColor else grayColor)
        binding.btnWeekView.backgroundTintList = if (view == "week") 
            android.content.res.ColorStateList.valueOf(primaryColor) else null
            
        binding.btnMonthView.setTextColor(if (view == "month") whiteColor else grayColor)
        binding.btnMonthView.backgroundTintList = if (view == "month") 
            android.content.res.ColorStateList.valueOf(primaryColor) else null
            
        binding.btnYearView.setTextColor(if (view == "year") whiteColor else grayColor)
        binding.btnYearView.backgroundTintList = if (view == "year") 
            android.content.res.ColorStateList.valueOf(primaryColor) else null
        
        loadAnalytics()
    }
    
    private fun observeViewModel() {
        viewModel.bmiHistory.observe(viewLifecycleOwner) { records ->
            if (records.isNotEmpty()) {
                setupBMIChart(records)
            }
        }
    }
    
    private fun setupBMIChart(records: List<com.ghm.personalgrowth.Database.BMIRecord>) {
        if (records.isEmpty()) {
            binding.chartBmi.clear()
            return
        }
        
        // Sort records by date (oldest first) to ensure proper X-axis ordering
        val sortedRecords = records.sortedBy { it.date }
        
        val entries = sortedRecords.mapIndexed { index, record ->
            Entry(index.toFloat(), record.bmiValue.toFloat())
        }
        
        if (entries.isNotEmpty()) {
            val dataSet = LineDataSet(entries, "BMI").apply {
                color = Color.parseColor("#0077FF")
                setCircleColor(Color.parseColor("#0077FF"))
                lineWidth = 2f
                circleRadius = 4f
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
            }
            
            val lineData = LineData(dataSet)
            binding.chartBmi.data = lineData
            
            // Set X-axis labels
            val labels = sortedRecords.map { dateFormat.format(it.date) }
            binding.chartBmi.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            binding.chartBmi.xAxis.granularity = 1f
            binding.chartBmi.xAxis.labelRotationAngle = -45f
            
            binding.chartBmi.invalidate() // Refresh chart
        } else {
            binding.chartBmi.clear()
        }
    }
    
    private fun setupNutritionChart() {
        lifecycleScope.launch {
            val calendar = Calendar.getInstance()
            val dateStringFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val entries = mutableListOf<BarEntry>()
            val labels = mutableListOf<String>()
            
            // Get last 7 days of data (oldest to newest for proper X-axis ordering)
            for (i in 0 until 7) {
                calendar.time = Date()
                calendar.add(Calendar.DAY_OF_YEAR, -(6 - i)) // Start from 6 days ago to today
                val dateString = dateStringFormat.format(calendar.time)
                
                val totalCalories = fitnessDatabase.fitnessDao().getTotalCaloriesForDate(dateString) ?: 0.0
                entries.add(BarEntry(i.toFloat(), totalCalories.toFloat()))
                labels.add(dateFormat.format(calendar.time))
            }
            
            // Only set data if we have entries
            if (entries.isNotEmpty()) {
                val dataSet = BarDataSet(entries, "Daily Calories").apply {
                    color = Color.parseColor("#FF6B6B")
                    valueTextColor = Color.BLACK
                    valueTextSize = 9f
                }
                
                val barData = BarData(dataSet)
                barData.barWidth = 0.8f
                
                binding.chartNutrition.data = barData
                binding.chartNutrition.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                binding.chartNutrition.xAxis.granularity = 1f
                binding.chartNutrition.xAxis.labelRotationAngle = -45f
                binding.chartNutrition.invalidate()
            } else {
                // Clear chart if no data
                binding.chartNutrition.clear()
            }
        }
    }
    
    private fun setupSleepChart() {
        lifecycleScope.launch {
            val calendar = Calendar.getInstance()
            val dateStringFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val entries = mutableListOf<Entry>()
            val labels = mutableListOf<String>()
            
            // Get last 7 days of sleep data (oldest to newest for proper X-axis ordering)
            for (i in 0 until 7) {
                calendar.time = Date()
                calendar.add(Calendar.DAY_OF_YEAR, -(6 - i)) // Start from 6 days ago to today
                val dateString = dateStringFormat.format(calendar.time)
                
                val sleepRecord = fitnessDatabase.fitnessDao().getSleepByDate(dateString)
                val sleepHours = sleepRecord?.sleepHours?.toFloat() ?: 0f
                entries.add(Entry(i.toFloat(), sleepHours))
                labels.add(dateFormat.format(calendar.time))
            }
            
            // Only set data if we have entries
            if (entries.isNotEmpty()) {
                val dataSet = LineDataSet(entries, "Sleep Hours").apply {
                    color = Color.parseColor("#9C27B0")
                    setCircleColor(Color.parseColor("#9C27B0"))
                    lineWidth = 2f
                    circleRadius = 4f
                    setDrawValues(true)
                    valueTextSize = 9f
                    mode = LineDataSet.Mode.CUBIC_BEZIER
                }
                
                val lineData = LineData(dataSet)
                binding.chartSleep.data = lineData
                binding.chartSleep.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                binding.chartSleep.xAxis.granularity = 1f
                binding.chartSleep.xAxis.labelRotationAngle = -45f
                binding.chartSleep.invalidate()
            } else {
                // Clear chart if no data
                binding.chartSleep.clear()
            }
        }
    }
    
    private fun loadAnalytics() {
        lifecycleScope.launch {
            // Calculate averages based on current view
            val days = when (currentView) {
                "week" -> 7
                "month" -> 30
                "year" -> 365
                else -> 7
            }
            
            // Load data
            viewModel.loadBMIRecords()
            viewModel.loadNutritionHistory(days)
            
            // Calculate averages
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -days)
            val dateStringFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val startDate = dateStringFormat.format(calendar.time)
            
            // Average calories
            var totalCalories = 0.0
            var calorieCount = 0
            for (i in 0 until days) {
                calendar.time = Date()
                calendar.add(Calendar.DAY_OF_YEAR, -i)
                val dateString = dateStringFormat.format(calendar.time)
                val dayCalories = fitnessDatabase.fitnessDao().getTotalCaloriesForDate(dateString)
                if (dayCalories != null && dayCalories > 0) {
                    totalCalories += dayCalories
                    calorieCount++
                }
            }
            val avgCalories = if (calorieCount > 0) (totalCalories / calorieCount).toInt() else 0
            binding.tvAvgCalories.text = avgCalories.toString()
            
            // Workout days
            val workouts = fitnessDatabase.fitnessDao().getAllWorkouts(days)
            val workoutDays = workouts.map { it.dateString }.distinct().size
            binding.tvWorkoutDays.text = workoutDays.toString()
            
            // Average sleep
            val sleepRecords = fitnessDatabase.fitnessDao().getSleepHistory(startDate, days)
            val avgSleepHours = if (sleepRecords.isNotEmpty()) {
                sleepRecords.map { it.sleepHours }.average()
            } else 0.0
            val hours = avgSleepHours.toInt()
            val minutes = ((avgSleepHours - hours) * 60).toInt()
            binding.tvAvgSleep.text = "${hours}h ${minutes}m"
            
            // Load charts
            setupNutritionChart()
            setupSleepChart()
            
            // Calculate week-over-week comparisons
            val weekOverWeek = calculateWeekOverWeekChanges(days, avgCalories, workoutDays, avgSleepHours)
            
            // Generate AI Insights
            generateAIInsights(avgCalories, workoutDays, avgSleepHours, weekOverWeek)
        }
    }
    
    private suspend fun calculateWeekOverWeekChanges(
        days: Int,
        currentAvgCalories: Int,
        currentWorkoutDays: Int,
        currentAvgSleep: Double
    ): WeekOverWeek {
        val calendar = Calendar.getInstance()
        val dateStringFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        
        // Calculate previous period
        calendar.time = Date()
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val previousPeriodEnd = calendar.time
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        val previousPeriodStart = calendar.time
        
        // Previous average calories
        var previousTotalCalories = 0.0
        var previousCalorieCount = 0
        for (i in 0 until days) {
            val checkDate = Calendar.getInstance().apply {
                time = previousPeriodStart
                add(Calendar.DAY_OF_YEAR, i)
            }
            val dateString = dateStringFormat.format(checkDate.time)
            val dayCalories = fitnessDatabase.fitnessDao().getTotalCaloriesForDate(dateString)
            if (dayCalories != null && dayCalories > 0) {
                previousTotalCalories += dayCalories
                previousCalorieCount++
            }
        }
        val previousAvgCalories = if (previousCalorieCount > 0) (previousTotalCalories / previousCalorieCount).toInt() else 0
        
        // Previous workout days
        val previousWorkouts = fitnessDatabase.fitnessDao().getWorkoutsInRange(
            dateStringFormat.format(previousPeriodStart),
            dateStringFormat.format(previousPeriodEnd)
        )
        val previousWorkoutDays = previousWorkouts.map { it.dateString }.distinct().size
        
        // Previous average sleep
        val previousSleepRecords = fitnessDatabase.fitnessDao().getSleepHistory(
            dateStringFormat.format(previousPeriodStart),
            days
        )
        val previousAvgSleep = if (previousSleepRecords.isNotEmpty()) {
            previousSleepRecords.map { it.sleepHours }.average()
        } else 0.0
        
        // Calculate percentage changes
        val calorieChange = if (previousAvgCalories > 0) {
            ((currentAvgCalories - previousAvgCalories).toDouble() / previousAvgCalories * 100).toInt()
        } else 0
        
        val workoutChange = if (previousWorkoutDays > 0) {
            ((currentWorkoutDays - previousWorkoutDays).toDouble() / previousWorkoutDays * 100).toInt()
        } else 0
        
        val sleepChange = if (previousAvgSleep > 0) {
            ((currentAvgSleep - previousAvgSleep) / previousAvgSleep * 100).toInt()
        } else 0
        
        return WeekOverWeek(calorieChange, workoutChange, sleepChange)
    }
    
    private fun generateAIInsights(
        avgCalories: Int,
        workoutDays: Int,
        avgSleep: Double,
        weekOverWeek: WeekOverWeek
    ) {
        if (avgCalories == 0 && workoutDays == 0) {
            binding.tvAiInsights.text = "Start tracking your nutrition and workouts to receive personalized AI insights!"
            return
        }
        
        lifecycleScope.launch {
            try {
                // Build context for AI
                val prompt = """
                    Analyze the following fitness data and provide a brief, motivating insight (max 100 words):
                    
                    Current Period ($currentView):
                    - Average daily calories: $avgCalories kcal
                    - Workout days: $workoutDays
                    - Average sleep: ${String.format("%.1f", avgSleep)} hours
                    
                    Week-over-week changes:
                    - Calories: ${if (weekOverWeek.calorieChange >= 0) "+" else ""}${weekOverWeek.calorieChange}%
                    - Workouts: ${if (weekOverWeek.workoutChange >= 0) "+" else ""}${weekOverWeek.workoutChange}%
                    - Sleep: ${if (weekOverWeek.sleepChange >= 0) "+" else ""}${weekOverWeek.sleepChange}%
                    
                    Provide ONE actionable tip based on the biggest area for improvement.
                """.trimIndent()
                
                val request = com.ghm.personalgrowth.model.OpenAIRequest(
                    model = "gpt-3.5-turbo",
                    messages = listOf(
                        com.ghm.personalgrowth.model.VisionMessage("system", "You are a supportive fitness coach providing brief, actionable insights."),
                        com.ghm.personalgrowth.model.VisionMessage("user", prompt)
                    ),
                    temperature = 0.7,
                    max_tokens = 150
                )
                
                val response = com.ghm.personalgrowth.api.OpenAIRetrofitInstance.openAIService.getCompletion(request)
                val aiInsight = response.choices.firstOrNull()?.message?.content as? String 
                    ?: "Keep up the great work! Consistency is key to reaching your fitness goals. 💪"
                
                binding.tvAiInsights.text = aiInsight
            } catch (e: Exception) {
                e.printStackTrace()
                // Fallback insights
                val insights = buildString {
                    append("📊 Your $currentView Summary:\n\n")
                    if (weekOverWeek.calorieChange != 0) {
                        append("• Calories: ${if (weekOverWeek.calorieChange > 0) "↑" else "↓"} ${kotlin.math.abs(weekOverWeek.calorieChange)}%\n")
                    }
                    if (weekOverWeek.workoutChange != 0) {
                        append("• Workouts: ${if (weekOverWeek.workoutChange > 0) "↑" else "↓"} ${kotlin.math.abs(weekOverWeek.workoutChange)}%\n")
                    }
                    if (weekOverWeek.sleepChange != 0) {
                        append("• Sleep: ${if (weekOverWeek.sleepChange > 0) "↑" else "↓"} ${kotlin.math.abs(weekOverWeek.sleepChange)}%\n")
                    }
                    append("\nKeep tracking to see your progress! 💪")
                }
                binding.tvAiInsights.text = insights
            }
        }
    }
    
    data class WeekOverWeek(
        val calorieChange: Int,
        val workoutChange: Int,
        val sleepChange: Int
    )
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

