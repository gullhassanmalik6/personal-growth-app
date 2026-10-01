package com.ghm.personalgrowth.model

data class Quote(
    val q: String,     // The quote
    val a: String,     // The author
    val imageUrl: String? = null // URL for image (nullable, added for flexibility)
)
