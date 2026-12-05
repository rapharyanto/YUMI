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

    /** Kolom lama, sudah tidak dipakai. Dibiarkan nullable untuk kompatibilitas. */
    @SerialName("price_range")
    val priceRange: String? = null,

    @SerialName("price_min")
    val priceMin: Int? = null,

    @SerialName("price_max")
    val priceMax: Int? = null,

    @SerialName("opening_hours")
    val openingHours: String,

    val location: String,

    val address: String? = null,
    val phone: String? = null,

    @SerialName("is_halal")
    val isHalal: Boolean = false,

    @SerialName("osm_id")
    val osmId: String? = null,

    val source: String = "manual",

    val rating: Double,
    val viewers: Int = 0,

    val tags: List<String> = emptyList(),

    val lat: Double? = null,
    val lng: Double? = null,

    val localImageRes: Int? = null,
) {
    /** Teks harga untuk UI, contoh "Rp15.000 - Rp45.000". Dibentuk dari price_min/price_max. */
    val priceText: String
        get() {
            val min = priceMin
            val max = priceMax
            return when {
                min != null && max != null && min != max -> "${min.rupiah()} - ${max.rupiah()}"
                min != null -> min.rupiah()
                max != null -> max.rupiah()
                else -> priceRange ?: "Belum ada info harga"
            }
        }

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

/** 15000 -> "Rp15.000" */
private fun Int.rupiah(): String =
    "Rp" + toString().reversed().chunked(3).joinToString(".").reversed()
