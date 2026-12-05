package org.umn.yumi.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Payload tulis ke tabel `profiles`.
 * `created_at`/`updated_at` tidak dikirim supaya memakai DEFAULT Postgres.
 */
@Serializable
data class ProfilSimpan(
    val id: String,
    val username: String,
    val email: String? = null,
    @SerialName("avatar_base64") val avatarBase64: String? = null,
)

/**
 * Payload tulis ke tabel `reviews`.
 * `id` sengaja tidak ada: kolomnya identity, diisi Postgres.
 */
@Serializable
data class UlasanBaru(
    @SerialName("restaurant_id") val restaurantId: Int,
    @SerialName("user_id") val userId: String,
    val username: String,
    val rating: Double,
    val komentar: String,
)
