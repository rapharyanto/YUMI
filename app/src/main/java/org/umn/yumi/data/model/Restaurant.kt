package org.umn.yumi.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class Restaurant(
    val id: Int,
    val name: String,
    val category: String,

    @SerialName("image_url")
    val imageUrl: String? = null,

    @SerialName("price_range")
    val priceRange: String,

    @SerialName("opening_hours")
    val openingHours: String,

    val location: String,
    val rating: Double,
    val viewers: Int = 0,

    val tags: List<String> = emptyList(),

    val lat: Double? = null,
    val lng: Double? = null,

    val localImageRes: Int? = null,
) {
    val ratingText: String
        get() = String.format(Locale.US, "%.1f", rating)

    val viewersText: String
        get() = when {
            viewers >= 1_000_000 -> String.format(Locale.US, "%.1fM", viewers / 1_000_000.0)
            viewers >= 1_000 -> String.format(Locale.US, "%.1fK", viewers / 1_000.0)
            else -> viewers.toString()
        }

    val imageModel: Any?
        get() = imageUrl ?: localImageRes
}
