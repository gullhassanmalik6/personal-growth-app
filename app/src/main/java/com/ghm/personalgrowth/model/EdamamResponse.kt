package com.ghm.personalgrowth.model

data class EdamamResponse(
    val hints: List<Hit>
)

data class Hit(
    val food: Food
)

data class Food(
    val label: String,
    val image: String?,
    val nutrients: Nutrients
)

data class Nutrients(
    val ENERC_KCAL: Double,
    val PROCNT: Double,
    val FAT: Double,
    val CHOCDF: Double,
    val FIBTG: Double,
    val SUGAR: Double?,
    val VITC: Double?,
    val VITD: Double?,
    val CA: Double?,
    val FE: Double?
)
