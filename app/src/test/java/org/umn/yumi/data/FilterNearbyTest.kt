package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.FilterNearby
import org.umn.yumi.data.model.RentangHarga
import org.umn.yumi.data.model.Restaurant
import java.util.Calendar

/**
 * Menguji chip filter di layar Nearby terhadap data asli berbentuk [Restaurant].
 *
 * Filter memakai kolom database: `opening_hours`, `rating`, `is_halal`,
 * `price_min`/`price_max`.
 */
class FilterNearbyTest {

    private fun resto(
        nama: String = "Resto",
        rating: Double = 4.0,
        halal: Boolean = true,
        buka: String = "24/7",
        hargaMin: Int? = 25_000,
        hargaMax: Int? = 50_000,
    ) = Restaurant(
        id = nama.hashCode(),
        name = nama,
        category = "Restoran",
        openingHours = buka,
        location = "Gading Serpong",
        rating = rating,
        isHalal = halal,
        priceMin = hargaMin,
        priceMax = hargaMax,
    )

    /** 5 Januari 2026 = Senin. Tanggal tetap supaya test tidak bergantung hari ini. */
    private fun waktu(hari: Int, jam: Int, menit: Int = 0): Calendar =
        Calendar.getInstance().apply {
            clear()
            val offset = (hari - Calendar.MONDAY + 7) % 7
            set(2026, Calendar.JANUARY, 5 + offset, jam, menit, 0)
        }

    @Test
    fun `filter kosong meloloskan semua resto`() {
        val daftar = listOf(resto("A", rating = 3.0), resto("B", rating = 5.0))
        assertEquals(2, FilterNearby().saring(daftar).size)
        assertFalse(FilterNearby().adaYangAktif)
    }

    @Test
    fun `rating 4_5 plus hanya meloloskan rating minimal 4_5`() {
        val filter = FilterNearby(ratingTinggi = true)
        assertFalse(filter.lolos(resto("A", rating = 4.4)))
        assertTrue(filter.lolos(resto("B", rating = 4.5)))
        assertTrue(filter.lolos(resto("C", rating = 4.9)))
    }

    @Test
    fun `halal hanya meloloskan resto halal`() {
        val filter = FilterNearby(hanyaHalal = true)
        assertTrue(filter.lolos(resto("A", halal = true)))
        assertFalse(filter.lolos(resto("B", halal = false)))
    }

    @Test
    fun `buka sekarang membandingkan jam database dengan jam perangkat`() {
        val filter = FilterNearby(bukaSekarang = true)
        val seninSiang = waktu(Calendar.MONDAY, 12)

        assertTrue(filter.lolos(resto("A", buka = "24/7"), seninSiang))
        assertTrue(filter.lolos(resto("B", buka = "Mo-Su 07:00-21:00"), seninSiang))
        assertFalse(filter.lolos(resto("C", buka = "Mo-Su 22:00-23:00"), seninSiang))
        // aturan per hari: Senin hanya sampai 23:00, jadi 23:30 sudah tutup
        assertFalse(filter.lolos(resto("D", buka = "Su-Th 10:00-23:00, Fr,Sa 10:00-24:00"), waktu(Calendar.MONDAY, 23, 30)))
        // Jumat malam masih buka
        assertTrue(filter.lolos(resto("E", buka = "Su-Th 10:00-23:00, Fr,Sa 10:00-24:00"), waktu(Calendar.FRIDAY, 23, 30)))
    }

    @Test
    fun `rentang harga memakai price_min`() {
        val bawah = FilterNearby(rentangHarga = RentangHarga.DI_BAWAH_25)
        assertTrue(bawah.lolos(resto("A", hargaMin = 20_000)))
        assertFalse(bawah.lolos(resto("B", hargaMin = 25_000)))

        val tengah = FilterNearby(rentangHarga = RentangHarga.DUA_PULUH_LIMA)
        assertTrue(tengah.lolos(resto("C", hargaMin = 25_000)))
        assertTrue(tengah.lolos(resto("D", hargaMin = 49_999)))
        assertFalse(tengah.lolos(resto("E", hargaMin = 50_000)))

        val atas = FilterNearby(rentangHarga = RentangHarga.DI_ATAS_100)
        assertTrue(atas.lolos(resto("F", hargaMin = 100_000)))
        assertFalse(atas.lolos(resto("G", hargaMin = 99_999)))
    }

    @Test
    fun `resto tanpa price_min tidak lolos filter harga`() {
        val filter = FilterNearby(rentangHarga = RentangHarga.DI_BAWAH_25)
        assertFalse(filter.lolos(resto("A", hargaMin = null)))
    }

    @Test
    fun `kombinasi beberapa filter harus lolos semuanya`() {
        val filter = FilterNearby(
            ratingTinggi = true,
            hanyaHalal = true,
            rentangHarga = RentangHarga.DUA_PULUH_LIMA,
        )
        val seninSiang = waktu(Calendar.MONDAY, 12)

        val cocok = resto("Cocok", rating = 4.8, halal = true, hargaMin = 30_000, buka = "Mo-Su 08:00-22:00")
        val ratingKurang = resto("RatingKurang", rating = 4.2, halal = true, hargaMin = 30_000)
        val tidakHalal = resto("TidakHalal", rating = 4.8, halal = false, hargaMin = 30_000)
        val hargaLuar = resto("HargaLuar", rating = 4.8, halal = true, hargaMin = 80_000)

        assertTrue(filter.lolos(cocok, seninSiang))
        assertFalse(filter.lolos(ratingKurang, seninSiang))
        assertFalse(filter.lolos(tidakHalal, seninSiang))
        assertFalse(filter.lolos(hargaLuar, seninSiang))
        assertEquals(1, filter.saring(listOf(cocok, ratingKurang, tidakHalal, hargaLuar), seninSiang).size)
    }
}
