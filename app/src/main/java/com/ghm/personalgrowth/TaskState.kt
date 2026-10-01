package com.ghm.personalgrowth

enum class TaskState {
    ASK_TASK_NAME,       // Ask for the task name
    ASK_DAY,             // Ask for the day
    ASK_TIME,            // Ask for the time
    ASK_REMINDER,        // Ask if the user wants a reminder
    ASK_REMINDER_TIME,   // Ask for the reminder time
    CONFIRMATION,        // Confirm task creation
    DONE                 // End of interaction
}