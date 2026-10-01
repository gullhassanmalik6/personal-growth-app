// WeekData.kt
package com.ghm.personalgrowth.model

import java.text.SimpleDateFormat
import java.util.*

/**
 * Data class representing a week's data for the timetable
 */
data class WeekData(
    val startDate: String,
    val endDate: String,
    val rangeString: String,
    val dates: List<String> // Explicit List type
) {
    companion object {
        fun createCurrentWeek(): WeekData {
            val calendar = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }

            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            val dayFormat = SimpleDateFormat("EEE dd", Locale.getDefault())

            val startDate = dateFormat.format(calendar.time)
            val dates = mutableListOf<String>()

            repeat(7) {
                dates.add(dayFormat.format(calendar.time).uppercase(Locale.getDefault()))
                calendar.add(Calendar.DAY_OF_MONTH, 1)
            }

            val endDate = dateFormat.format(calendar.time)

            return WeekData(
                startDate = startDate,
                endDate = endDate,
                rangeString = "${startDate.split(",")[0]} - ${endDate.split(",")[0]}, ${endDate.split(",")[1].trim()}",
                dates = dates
            )
        }
    }
}