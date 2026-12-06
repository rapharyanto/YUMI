package org.umn.yumi.data.repository

import java.util.Locale

/**
 * Kecamatan tempat user berada, di-cache supaya tidak memanggil Nominatim
 * berkali-kali.
 *
 * Header (Beranda, Jelajah, Peta, Profil) memakai ini untuk mengubah label
 * "Gading Serpong" yang dulu ditulis mati menjadi nama kecamatan posisi user
 * sekarang. Nominatim membatasi 1 permintaan/detik, jadi hasil terakhir
 * disimpan dan dipakai ulang selama user belum bergeser jauh.
 */
object PencariWilayah {

    private val repo = WilayahRepository()

    /** Kecamatan terakhir yang berhasil dibaca (null = belum pernah). */
    var kecamatan: String? = null
        private set

    /** Jalan terakhir (dipakai kalau nanti butuh label lebih detail). */
    var jalan: String? = null
        private set

    private var kunciTerakhir: String? = null

    /**
     * Nama kecamatan untuk koordinat [lat],[lng].
     *
     * Kalau user masih di sekitar titik yang sama (±110 m), hasil lama
     * langsung dipakai tanpa menembak jaringan. Kalau permintaan gagal,
     * hasil terakhir tetap dikembalikan supaya header tidak berkedip kosong.
     */
    suspend fun cari(lat: Double, lng: Double): String? {
        val kunci = String.format(Locale.US, "%.3f,%.3f", lat, lng)
        if (kunci == kunciTerakhir && kecamatan != null) return kecamatan

        val hasil = repo.cari(lat, lng) ?: return kecamatan
        val nama = hasil.kecamatan
        if (!nama.isNullOrBlank()) {
            kecamatan = nama
            jalan = hasil.jalan
            kunciTerakhir = kunci
        }
        return kecamatan
    }

    /** Dipakai saat logout supaya header tidak menampilkan lokasi user lama. */
    fun kosongkan() {
        kecamatan = null
        jalan = null
        kunciTerakhir = null
    }
}
