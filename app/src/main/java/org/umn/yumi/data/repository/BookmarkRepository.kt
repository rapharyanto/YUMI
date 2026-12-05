package org.umn.yumi.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import org.umn.yumi.data.SupabaseProvider
import org.umn.yumi.data.model.BookmarkUser

/** Baca/tulis tabel `bookmarks` — satu baris per (user, resto). */
class BookmarkRepository {

    private val client: SupabaseClient
        get() = SupabaseProvider.client

    suspend fun idUser(userId: String): List<Int> =
        client.from(TABLE).select {
            filter { eq("user_id", userId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<BookmarkUser>().map { it.restaurantId }

    suspend fun tambah(userId: String, restoId: Int) {
        client.from(TABLE).insert(BookmarkUser(userId, restoId))
    }

    suspend fun hapus(userId: String, restoId: Int) {
        client.from(TABLE).delete {
            filter {
                eq("user_id", userId)
                eq("restaurant_id", restoId)
            }
        }
    }

    private companion object {
        const val TABLE = "bookmarks"
    }
}
