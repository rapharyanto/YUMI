package org.umn.yumi.data.repository

/**
 * Mendeteksi apakah ucapan user berupa PERMINTAAN DIANTAR ke resto
 * ("gw mau ke resto X, arahin ya") — bukan sekadar bertanya.
 *
 * Kalau ya, layar Voice AI langsung membuka halaman detail resto tersebut.
 */
object NiatTujuan {

    private val PENANDA = listOf(
        "mau ke", "pengen ke", "pingin ke", "pergi ke", "jalan ke", "menuju",
        "arahin", "arahkan", "antar ", "kesana", "ke sana", "mampir",
    )

    fun adaNiat(teks: String): Boolean {
        val t = teks.lowercase()
        return PENANDA.any { t.contains(it) }
    }
}
