package org.umn.yumi.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import org.umn.yumi.data.SupabaseProvider
import org.umn.yumi.data.model.Ulasan
import org.umn.yumi.data.model.UlasanBaru

/** Baca/tulis tabel `reviews` — ulasan user untuk tiap resto. */
class UlasanRepository {

    private val client: SupabaseClient
        get() = SupabaseProvider.client

    suspend fun untukResto(restoId: Int): List<Ulasan> =
        client.from(TABLE).select {
            filter { eq("restaurant_id", restoId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<Ulasan>()

    suspend fun untukUser(userId: String): List<Ulasan> =
        client.from(TABLE).select {
            filter { eq("user_id", userId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<Ulasan>()

    suspend fun kirim(baru: UlasanBaru) {
        client.from(TABLE).insert(baru)
    }

    private companion object {
        const val TABLE = "reviews"
    }
}
