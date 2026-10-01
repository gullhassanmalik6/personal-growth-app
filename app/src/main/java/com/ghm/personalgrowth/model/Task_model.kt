package com.ghm.personalgrowth.model

import java.util.Date

data class Task_model(
    val name: String,
    val date: String,
    var isCompleted: Boolean = false,
    val description: String,
    val startTime: Date,
    val endTime: Date,
    val alertEnabled: Boolean,
    val selectedDate: Date? // Nullable if not always required
)
