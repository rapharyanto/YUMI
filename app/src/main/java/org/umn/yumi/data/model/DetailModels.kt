package org.umn.yumi.data.model

/** Data statis halaman detail restoran. */
data class RestoDetailData(
    val name: String,
    val category: String,
    val image: Int,
    val location: String,
    val rating: String,
    val priceRange: String,
    val distance: String,
    val openingHours: String,
    val menuName: String,
    val menuDescription: String,
    val menuPrice: String,
    val review: String,
    val reviewCount: String
)
