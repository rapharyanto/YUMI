package org.umn.yumi.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.umn.yumi.data.model.jarakDari
import org.umn.yumi.data.repository.RestaurantRepository

/**
 * Uji jalur data di device fisik: Repository -> SupabaseProvider ->
 * supabase-kt (Ktor Android engine) -> HTTPS -> PostgREST -> Postgres.
 *
 * Sengaja TANPA Compose dan tanpa Activity. Yang dibuktikan di sini adalah
 * jaringan dan dekodifikasi di runtime Android sesungguhnya, yaitu bagian
 * yang tidak bisa dijangkau unit test JVM (Ktor Android engine tidak ada
 * di JVM). UI-nya sendiri diverifikasi terpisah dengan menjalankan app.
 *
 * Semua nilai yang di-assert adalah baris asli di project yumi.
 *
 * Jalankan:
 *   ./gradlew :app:connectedDebugAndroidTest \
 *     -Pandroid.testInstrumentationRunnerArguments.class=org.umn.yumi.data.RestaurantRepositoryLiveTest
 */
@RunWith(AndroidJUnit4::class)
class RestaurantRepositoryLiveTest {

    @Test
    fun getRestaurantsMengembalikanTujuhBarisDariSupabase(): Unit = runBlocking {
        val restos = RestaurantRepository().getRestaurants()

        assertEquals("jumlah baris di database", 7, restos.size)

        val byName = restos.associateBy { it.name }
        listOf(
            "Kopi Kenangan",
            "Kwetiau 28 AHo",
            "McDonald's",
            "Podjok Selera Nusantara",
            "Warton Gading Serpong",
            "Five Monkeys Burger",
            "Kedai Sambal Cobek Bu Yudhi",
        ).forEach { nama ->
            assertTrue("resto '$nama' seharusnya ada di hasil query", byName.containsKey(nama))
        }

        // Urutan dari `order("rating", Order.DESCENDING)` di repository.
        val ratings = restos.map { it.rating }
        assertEquals("harus urut rating menurun", ratings.sortedDescending(), ratings)
    }

    @Test
    fun nilaiTurunanDihitungBenarDariDataAsli(): Unit = runBlocking {
        val kopi = RestaurantRepository().getRestaurants().first { it.name == "Kopi Kenangan" }

        assertEquals(1, kopi.id)
        assertEquals(4.8, kopi.rating, 0.0001)
        assertEquals(15400, kopi.viewers)
        assertEquals("Kedai Kopi, Roti & Minuman", kopi.category)
        assertEquals(15000, kopi.priceMin)
        assertEquals(45000, kopi.priceMax)
        assertEquals("Rp15.000 - Rp45.000", kopi.priceText)
        assertEquals("Buka 08.00 - 22.00", kopi.openingHours)
        assertEquals("Ruko Bolsena, Kabupaten Tangerang", kopi.location)
        assertEquals(listOf("Halal", "Kopi", "Roti", "Enak", "Nongkrong"), kopi.tags)

        // Format tampilan yang dipakai kartu resto.
        assertEquals("4.8", kopi.ratingText)
        assertEquals("15.4K", kopi.viewersText)

        // Haversine dari lat/lng di database, bukan angka hardcoded.
        assertEquals("\u00b12.2 km", kopi.jarakDari())

        // image_url masih NULL -> UI jatuh ke drawable lokal via LocalRestoImages.
        assertNull(kopi.imageUrl)
    }

    @Test
    fun getRestaurantByIdMengembalikanSatuBaris(): Unit = runBlocking {
        val repo = RestaurantRepository()

        val satu = repo.getRestaurantById(1)
        assertTrue("id 1 seharusnya ada", satu != null)
        assertEquals("Kopi Kenangan", satu!!.name)

        assertNull("id yang tidak ada harus null, bukan exception", repo.getRestaurantById(999999))
    }

    @Test
    fun searchRestaurantsMencariCaseInsensitive(): Unit = runBlocking {
        val hasil = RestaurantRepository().searchRestaurants("kwetiau")

        assertTrue("pencarian 'kwetiau' harus menemukan Kwetiau 28 AHo", hasil.isNotEmpty())
        assertEquals("Kwetiau 28 AHo", hasil.first().name)
    }
}
