package org.umn.yumi.data.model

/**
 * Kosakata tag yang dipakai kolom `restaurants.tags`.
 *
 * Kenapa dipusatkan di sini: tag yang sama dibaca oleh dua tempat berbeda —
 * ViewModel (menyusun subjudul kartu) dan UI (memilih warna chip). Kalau
 * daftarnya ditulis ulang di masing-masing tempat, cepat atau lambat
 * keduanya tidak sinkron dan chip berubah warna tanpa sebab.
 *
 * Isian database diturunkan dari data yang memang ada di baris resto itu
 * (lihat `supabase/seed_tags.sql`):
 *
 *   1. [HALAL] / [NON_HALAL]  <- kolom `is_halal`
 *   2. [JAM]                  <- kolom `opening_hours`
 *   3. tipe tempat            <- kolom `category` ("Kafe" / "Cepat Saji" / "Restoran")
 *   4. jenis kuliner          <- tag OSM lama + nama resto
 *   5. [SUASANA]              <- sifat tempat yang terlihat dari data
 */
object TagResto {

    const val HALAL = "Halal"
    const val NON_HALAL = "Non-Halal"

    /** Status halal — selalu jadi chip pertama di kartu. */
    val STATUS: Set<String> = setOf(HALAL, NON_HALAL)

    /**
     * Pola jam buka. Satu resto hanya mendapat SATU tag jam, dipilih dengan
     * prioritas: 24 Jam > Buka Malam > Tutup Larut > Buka Pagi > Buka Siang.
     */
    val JAM: Set<String> = setOf(
        "24 Jam",
        "Buka Pagi",
        "Buka Siang",
        "Buka Malam",
        "Tutup Larut",
    )

    /** Sifat tempat / info praktis, bukan jenis makanan. */
    val SUASANA: Set<String> = setOf(
        "Nongkrong",
        "Karaoke",
        "Ramah Kantong",
        "Sarapan",
        "Aesthetic",
        "Wi-Fi",
        "Casual Dinner",
        "Antrian Panjang",
    )

    /** Tag yang menerangkan makanan atau tipe tempat (bukan status & jam). */
    fun kuliner(tags: List<String>): List<String> =
        tags.filterNot { it in STATUS || it in JAM }

    /** Tag info: jam buka dan suasana. Dipakai untuk warna chip biru. */
    fun info(tags: List<String>): List<String> =
        tags.filter { it in JAM || it in SUASANA }

    /**
     * Subjudul kartu: "Restoran • Bakmi, Kuliner Tionghoa".
     *
     * Status halal & jam buka sengaja dilewati karena keduanya sudah tampil
     * sebagai chip — menuliskannya dua kali di satu kartu hanya menambah
     * kebisingan. Tag tipe tempat yang sama dengan kategori juga dibuang,
     * supaya tidak muncul "Restoran • Restoran".
     */
    fun subjudul(tags: List<String>, kategori: String): String {
        val kuliner = kuliner(tags)
            .filterNot { it.equals(kategori, ignoreCase = true) }
            .take(2)
        if (kuliner.isEmpty()) return kategori
        return "$kategori \u2022 ${kuliner.joinToString(", ")}"
    }
}
