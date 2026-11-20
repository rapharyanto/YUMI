package org.umn.yumi.data.model

/** Satu kartu review di halaman Jelajah. */
data class ExploreReview(
    val name: String,
    val badge: String,
    val level: String,
    val place: String,
    val taste: String,
    val atmosphere: String,
    val price: String,
    val description: String,
    val image: Int,
    val avatar: Int,
    val restoName: String
)
