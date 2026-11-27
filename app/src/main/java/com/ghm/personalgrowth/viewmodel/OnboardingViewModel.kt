package com.ghm.personalgrowth.viewmodel

import androidx.lifecycle.ViewModel

class OnboardingViewModel : ViewModel() {
    val goals = linkedSetOf("lose_weight", "improve_fitness")
    var name: String = "Alex"
    var age: String = "28"
    var gender: String = "Male"
    var heightCm: String = "175"
    var weightKg: String = "70"
    var photoPath: String? = null
    var activityLevel: String = "light"
    val interests = linkedSetOf(
        "workout_home",
        "steps",
        "nutrition",
        "sleep",
        "water",
        "tasks",
        "schedule",
        "habits"
    )
}
