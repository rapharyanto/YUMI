package org.umn.yumi.ui.screens.homepage

import org.umn.yumi.R

/**
 * Cadangan gambar berbasis nama resto.
 *
 * Kenapa perlu: baris dari Supabase punya `localImageRes = null` (kolom itu
 * tidak ada di database). Kalau `image_url` juga masih NULL -- misalnya gambar
 * belum diupload ke bucket Storage -- maka `Restaurant.imageModel` jadi null
 * dan kartu resto menampilkan logo YUMI, bukan foto makanannya.
 *
 * Peta ini menutup celah itu: selama nama restonya dikenal, foto lokal tetap
 * dipakai. Setelah `image_url` terisi, URL dari Storage yang menang karena
 * dicek lebih dulu.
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
