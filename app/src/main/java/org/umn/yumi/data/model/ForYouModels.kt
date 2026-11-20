package org.umn.yumi.data.model

/** Detail tampilan kartu rekomendasi For You. */
data class RestaurantDetails(
    val price: String,
    val hours: String,
    val location: String,
    val distance: String,
    val rating: String,
    val viewers: String,
    val tags: List<String>
)
