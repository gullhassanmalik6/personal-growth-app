package com.ghm.personalgrowth.model

data class CardItem(
    val title: String,         // Author's name
    val description: String,   // Quote text
    val imageUrl: String? = null // URL for image (nullable)
)
