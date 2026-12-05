package org.umn.yumi.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Satu baris tabel `profiles`. id = Firebase UID (atau "tamu-xxxx"). */
@Serializable
data class ProfilUser(
    val id: String,
    val username: String,
    val email: String? = null,
    @SerialName("avatar_base64") val avatarBase64: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

/** Satu baris tabel `bookmarks`. */
@Serializable
data class BookmarkUser(
    @SerialName("user_id") val userId: String,
    @SerialName("restaurant_id") val restaurantId: Int,
)

/** Satu baris tabel `reviews`. */
@Serializable
data class Ulasan(
    val id: Long? = null,
    @SerialName("restaurant_id") val restaurantId: Int,
    @SerialName("user_id") val userId: String,
    val username: String,
    val rating: Double,
    val komentar: String,
    @SerialName("created_at") val createdAt: String? = null,
) {
    /** "2026-12-05T10:22:31.123+00:00" -> "05 Des 2026" */
    val tanggalTeks: String
        get() {
            val t = createdAt ?: return ""
            return try {
                val tanggal = t.substring(0, 10)
                val bulan = listOf(
                    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
                    "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
                )
                val b = tanggal.substring(5, 7).toIntOrNull() ?: return tanggal
                "${tanggal.substring(8, 10)} ${bulan[b - 1]} ${tanggal.substring(0, 4)}"
            } catch (e: Exception) {
                t.take(10)
            }
        }
}
