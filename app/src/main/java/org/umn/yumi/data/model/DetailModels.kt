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

    /** URL "Foto Gedung" dari database (null = pakai drawable lokal). */
    val fotoGedung: String? = null,

    /** 5 URL "Foto Menu Populer" dari database (kosong = pakai drawable lokal). */
    val menuFoto: List<String> = emptyList(),
) {

    /**
     * Foto Gedung siap render.
     *
     * Sengaja TIDAK memakai drawable yang sudah dipilih di sini: rantai
     * cadangannya harus persis sama dengan `Restaurant.fotoGedungModel`
     * (`foto_gedung` -> `image_url` -> drawable per nama -> drawable per
     * kategori -> drawable bergilir), supaya resto yang sama tampil dengan
     * foto yang sama di Detail maupun di kartu For You/Nearby/Peta/Profil.
     */
    val fotoGedungModel: Any
        get() = FotoResto.gedung(
            id = id,
            nama = name,
            kategori = category,
            url = fotoGedung ?: imageUrl,
        )

    /**
     * Daftar "Menu Populer" berisi nama + perkiraan harga, siap ditampilkan
     * sebagai list card. Nama diambil dari nama file foto menu, jadi panjangnya
     * mengikuti jumlah foto yang benar-benar ada (3-5), bukan selalu 5.
     */
    val daftarMenuPopuler: List<ItemMenuPopuler>
        get() = FotoResto.itemMenu(menuFoto)

    /** Kolom `viewers` di database masih 0 untuk sebagian resto. */
    val penonton: String
        get() = if (viewers.isBlank() || viewers == "0") {
            "Belum ada data penonton"
        } else {
            "$viewers orang melihat"
        }
}
