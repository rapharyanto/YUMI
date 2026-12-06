package org.umn.yumi.data.model

/**
 * Data yang ditampilkan halaman Detail Restoran.
 *
 * Seluruh isinya dipetakan dari satu baris tabel `restaurants` (lihat
 * `keDetail()`), jadi tidak ada lagi data karangan. Kolom menu/ulasan tidak
 * ada di database, sehingga halaman detail menampilkan tag & rating asli.
 */
data class RestoDetailData(
    val id: Int = 0,
    val name: String,
    val category: String,
    val image: Int,
    val imageUrl: String? = null,
    val location: String,
    val rating: String,
    val priceRange: String,
    val distance: String,
    val openingHours: String,
    val bukaSekarang: Boolean? = null,
    val tags: List<String> = emptyList(),
    val isHalal: Boolean = false,
    val viewers: String = "0",
    val priceMin: Int? = null,
    val priceMax: Int? = null,
    val phone: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
) {
    /** Kolom `viewers` di database masih 0 untuk sebagian resto. */
    val penonton: String
        get() = if (viewers.isBlank() || viewers == "0") {
            "Belum ada data penonton"
        } else {
            "$viewers orang melihat"
        }
}
