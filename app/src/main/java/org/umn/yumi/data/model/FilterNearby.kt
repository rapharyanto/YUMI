package org.umn.yumi.data.model

import java.util.Calendar

/**
 * Pilihan rentang harga untuk chip "Harga".
 *
 * Batasnya mengikuti sebaran `price_min` di database (15.000 - 100.000):
 *   < 25rb: 11 resto | 25-50rb: 41 | 50-100rb: 10 | > 100rb: 2
 * Penyaringan memakai `price_min`, yaitu harga termurah yang ditawarkan resto.
 */
enum class RentangHarga(val label: String, val min: Int, val max: Int) {
    SEMUA("Semua harga", 0, Int.MAX_VALUE),
    DI_BAWAH_25("Di bawah Rp25.000", 0, 25_000),
    DUA_PULUH_LIMA("Rp25.000 - Rp50.000", 25_000, 50_000),
    LIMA_PULUH("Rp50.000 - Rp100.000", 50_000, 100_000),
    DI_ATAS_100("Di atas Rp100.000", 100_000, Int.MAX_VALUE),
}

/**
 * Aturan filter chip di layar Nearby.
 *
 * Sengaja dipisah jadi kelas murni tanpa Android/network supaya bisa diuji
 * langsung: apakah "Buka Sekarang", "Rating 4.5+", "Halal", dan rentang harga
 * benar-benar menyaring resto sesuai data di database.
 */
data class FilterNearby(
    val bukaSekarang: Boolean = false,
    val ratingTinggi: Boolean = false,
    val hanyaHalal: Boolean = false,
    val rentangHarga: RentangHarga = RentangHarga.SEMUA,
) {

    val adaYangAktif: Boolean
        get() = bukaSekarang || ratingTinggi || hanyaHalal || rentangHarga != RentangHarga.SEMUA

    /** true kalau resto lolos SEMUA filter yang sedang aktif. */
    fun lolos(r: Restaurant, sekarang: Calendar = Calendar.getInstance()): Boolean {
        if (bukaSekarang && JamBuka.sedangBuka(r.openingHours, sekarang) != true) return false
        if (ratingTinggi && r.rating < RATING_MIN) return false
        if (hanyaHalal && !r.isHalal) return false
        if (rentangHarga != RentangHarga.SEMUA) {
            val termurah = r.priceMin ?: return false
            if (termurah < rentangHarga.min || termurah >= rentangHarga.max) return false
        }
        return true
    }

    fun saring(daftar: List<Restaurant>, sekarang: Calendar = Calendar.getInstance()): List<Restaurant> =
        daftar.filter { lolos(it, sekarang) }

    companion object {
        const val RATING_MIN = 4.5
    }
}
