package com.ghm.personalgrowth.model

data class PexelsResponse(
    val photos: List<Photo>
)

data class Photo(
    val id: Int,
    val src: Src
)

data class Src(
    val original: String,
    val large: String,
    val medium: String,
    val small: String,
    val portrait: String,
    val landscape: String
)
