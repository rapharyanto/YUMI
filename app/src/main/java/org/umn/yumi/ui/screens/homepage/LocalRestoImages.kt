package org.umn.yumi.ui.screens.homepage

import org.umn.yumi.R

/**
 * Cadangan gambar berbasis nama resto.
 *
 * Kenapa perlu: baris dari Supabase punya `localImageRes = null` (kolom itu
 * tidak ada di database). Kalau `foto_gedung`/`image_url` juga masih NULL --
 * misalnya gambar belum diupload ke bucket Storage -- maka foto resto harus
 * diambil dari drawable lokal.
 *
 * Peta ini menutup celah itu untuk resto yang namanya dikenal. Pemakaiannya
 * lewat `data/model/FotoResto.kt` (fungsi `gedung`), bukan dipanggil langsung
 * oleh layar, supaya semua layar memakai foto yang sama.
 */
object LocalRestoImages {

    private val byName: Map<String, Int> = mapOf(
        "Kopi Kenangan" to R.drawable.kopi_kenangan_food,
        "Kwetiau 28 AHo" to R.drawable.kwetiau_aho,
        "McDonald's" to R.drawable.mekdi,
        "Podjok Selera Nusantara" to R.drawable.podjok_nusantara,
        "Warton Gading Serpong" to R.drawable.warton,
        "Five Monkeys Burger" to R.drawable.five_monkeys,
        "Kedai Sambal Cobek Bu Yudhi" to R.drawable.bu_yudhi,
    )

    /**
     * Drawable lokal untuk nama resto, atau null kalau tidak dikenal.
     *
     * Database menyimpan nama panjang ("Kopi Kenangan Ruko Bolsena"),
     * sedangkan peta ini memakai nama pendek. Karena itu dicocokkan persis
     * dulu, lalu jatuh ke pencocokan potongan nama.
     */
    fun forName(name: String): Int? =
        byName[name] ?: byName.entries
            .firstOrNull { name.contains(it.key, ignoreCase = true) }
            ?.value
}
