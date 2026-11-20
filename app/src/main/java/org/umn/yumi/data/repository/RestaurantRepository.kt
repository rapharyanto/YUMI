package org.umn.yumi.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import org.umn.yumi.data.SupabaseProvider
import org.umn.yumi.data.local.DummyRestaurants
import org.umn.yumi.data.model.Restaurant

class RestaurantRepository {

    private val client: SupabaseClient
        get() = SupabaseProvider.client

    /** Data cadangan offline, dipakai ViewModel kalau fetch Supabase gagal. */
    fun getFallbackRestaurants(): List<Restaurant> = DummyRestaurants.fallback

    suspend fun getRestaurants(limit: Long = 30): List<Restaurant> =
        client.from(TABLE).select {
            order("rating", Order.DESCENDING)
            limit(limit)
        }.decodeList<Restaurant>()

    suspend fun getRestaurantById(id: Int): Restaurant? =
        client.from(TABLE).select {
            filter { eq("id", id) }
            limit(1)
        }.decodeSingleOrNull<Restaurant>()

    suspend fun searchRestaurants(query: String, limit: Long = 20): List<Restaurant> =
        client.from(TABLE).select {
            filter { ilike("name", "%$query%") }
            order("rating", Order.DESCENDING)
            limit(limit)
        }.decodeList<Restaurant>()

    private companion object {
        const val TABLE = "restaurants"
    }
}
