package org.umn.yumi.data

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.jarakDari

/**
 * Fixture `restaurants_select_all.json` adalah payload ASLI hasil
 * GET /rest/v1/restaurants?select=* pada project yumi
 * (ref iqahnddcwgivhwvmrxvv), direkam 2026-11-16.
 *
 * `select=*` adalah yang dikirim RestaurantRepository.getRestaurants() --
 * supabase-kt tidak mengirim daftar kolom kalau tidak dispesifikkan, jadi
 * PostgREST mengembalikan SEMUA kolom termasuk `created_at`, yang tidak ada
 * di model Restaurant.
 *
 * supabase-kt 3.1.4 memakai `Json { ignoreUnknownKeys = true }` sebagai
 * serializer default (SupabaseClientBuilder.kt:70), jadi kolom ekstra itu
 * diabaikan. Test terakhir membuktikan konfigurasi itu memang diperlukan.
 */
class RestaurantDecodingTest {

    /** Persis konfigurasi serializer default supabase-kt. */
    private val json = Json { ignoreUnknownKeys = true }

    private val serializer = ListSerializer(Restaurant.serializer())

    private fun fixture(): String =
        javaClass.classLoader!!
            .getResourceAsStream("restaurants_select_all.json")!!
            .bufferedReader()
            .use { it.readText() }

    private fun decoded(): List<Restaurant> =
        json.decodeFromString(serializer, fixture())

    @Test
    fun `kolom created_at yang tidak ada di model tidak menggagalkan decoding`() {
        assertTrue(
            "fixture seharusnya membawa created_at",
            fixture().contains("created_at")
        )
        assertEquals(7, decoded().size)
    }

    @Test
    fun `tujuh resto ter-decode dengan field yang benar`() {
        val pertama = decoded().first()

        assertEquals(1, pertama.id)
        assertEquals("Kopi Kenangan", pertama.name)
        assertEquals("Kedai Kopi, Roti & Minuman", pertama.category)
        assertEquals(4.8, pertama.rating, 0.0001)
        assertEquals(15400, pertama.viewers)
        assertEquals("Rp15.000 - Rp45.000 per orang", pertama.priceRange)
        assertEquals("Buka 08.00 - 22.00", pertama.openingHours)
        assertEquals(
            listOf("Halal", "Kopi", "Roti", "Enak", "Nongkrong"),
            pertama.tags
        )
        assertNull("image_url masih NULL di database", pertama.imageUrl)
        assertNull("bukan dari data dummy", pertama.localImageRes)
    }

    @Test
    fun `ratingText dan viewersText cocok dengan format kartu resto`() {
        val byName = decoded().associateBy { it.name }

        assertEquals("4.8", byName.getValue("Kopi Kenangan").ratingText)
        assertEquals("15.4K", byName.getValue("Kopi Kenangan").viewersText)
        assertEquals("17.0K", byName.getValue("McDonald's").viewersText)
        assertEquals("10.2K", byName.getValue("Kedai Sambal Cobek Bu Yudhi").viewersText)
        assertEquals("5.6K", byName.getValue("Five Monkeys Burger").viewersText)
        assertEquals("2.4K", byName.getValue("Warton Gading Serpong").viewersText)
        assertEquals("1.3K", byName.getValue("Podjok Selera Nusantara").viewersText)
        assertEquals("1.2K", byName.getValue("Kwetiau 28 AHo").viewersText)
    }

    @Test
    fun `jarak Haversine dari koordinat database cocok dengan angka di UI lama`() {
        val byName = decoded().associateBy { it.name }
        val plusminus = "\u00b1"

        assertEquals(plusminus + "2.2 km", byName.getValue("Kopi Kenangan").jarakDari())
        assertEquals(plusminus + "300 m", byName.getValue("Kwetiau 28 AHo").jarakDari())
        assertEquals(plusminus + "300 m", byName.getValue("McDonald's").jarakDari())
        assertEquals(plusminus + "390 m", byName.getValue("Podjok Selera Nusantara").jarakDari())
        assertEquals(plusminus + "450 m", byName.getValue("Warton Gading Serpong").jarakDari())
        assertEquals(plusminus + "742 m", byName.getValue("Five Monkeys Burger").jarakDari())
        assertEquals(plusminus + "1.1 km", byName.getValue("Kedai Sambal Cobek Bu Yudhi").jarakDari())
    }

    @Test
    fun `hasil query sudah urut rating tertinggi lebih dulu`() {
        val ratings = decoded().map { it.rating }
        assertEquals(ratings.sortedDescending(), ratings)
    }

    @Test
    fun `Json strict tanpa ignoreUnknownKeys memang gagal - config itu diperlukan`() {
        val strict = Json { }
        val gagal = runCatching {
            strict.decodeFromString(serializer, fixture())
        }.isFailure
        assertTrue(
            "Json default seharusnya menolak kolom created_at yang tak dikenal",
            gagal
        )
    }
}
