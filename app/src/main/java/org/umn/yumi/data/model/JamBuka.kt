package org.umn.yumi.data.model

import java.util.Calendar

/**
 * Membaca kolom `opening_hours` (format OpenStreetMap) untuk menentukan
 * apakah sebuah resto sedang buka pada saat ini.
 *
 * Contoh format yang didukung:
 *  - "24/7"
 *  - "Mo-Su 07:00-21:00"
 *  - "Su-Th 10:00-23:00, Fr,Sa 10:00-24:00"
 *  - "Mo-Su,PH 10:00-22:00"
 *
 * Mengembalikan null kalau formatnya tidak dikenali, supaya UI bisa memilih
 * untuk tidak menampilkan badge sama sekali daripada menampilkan info salah.
 */
object JamBuka {

    private val KODE_HARI = mapOf(
        "su" to Calendar.SUNDAY,
        "mo" to Calendar.MONDAY,
        "tu" to Calendar.TUESDAY,
        "we" to Calendar.WEDNESDAY,
        "th" to Calendar.THURSDAY,
        "fr" to Calendar.FRIDAY,
        "sa" to Calendar.SATURDAY,
    )

    // Grup hari boleh kosong; pemisahan aturan memakai findAll, BUKAN split(","),
    // karena daftar hari sendiri memakai koma ("Fr,Sa").
    private val POLA = Regex("""([A-Za-z,\-]*)\s*(\d{1,2}):(\d{2})\s*-\s*(\d{1,2}):(\d{2})""")

    fun sedangBuka(openingHours: String?, sekarang: Calendar = Calendar.getInstance()): Boolean? {
        if (openingHours.isNullOrBlank()) return null
        val teks = openingHours.trim()
        if (teks.contains("24/7")) return true

        val hariIni = sekarang.get(Calendar.DAY_OF_WEEK)
        val menitSekarang = sekarang.get(Calendar.HOUR_OF_DAY) * 60 + sekarang.get(Calendar.MINUTE)
        val daftarAturan = POLA.findAll(teks).toList()
        if (daftarAturan.isEmpty()) return null

        for (m in daftarAturan) {
            val bagian = m.destructured
            if (!hariCocok(bagian.component1(), hariIni)) continue

            val mulai = bagian.component2().toInt() * 60 + bagian.component3().toInt()
            val selesai = bagian.component4().toInt() * 60 + bagian.component5().toInt()
            val buka = if (selesai >= mulai) {
                menitSekarang in mulai until selesai
            } else {
                // lewat tengah malam, contoh 18:00-02:00
                menitSekarang >= mulai || menitSekarang < selesai
            }
            if (buka) return true
        }
        return false
    }

    private fun hariCocok(spec: String?, hariIni: Int): Boolean {
        if (spec.isNullOrBlank()) return true
        val bersih = spec.lowercase().replace("ph", "")
        if (bersih.isBlank()) return true

        for (bagian in bersih.split(",")) {
            val b = bagian.trim()
            if (b.isEmpty()) continue
            if (b.contains("-")) {
                val potong = b.split("-")
                val dari = KODE_HARI[potong.getOrNull(0)?.trim()]
                val sampai = KODE_HARI[potong.getOrNull(1)?.trim()]
                if (dari != null && sampai != null) {
                    if (dari <= sampai) {
                        if (hariIni in dari..sampai) return true
                    } else {
                        // rentang membungkus akhir minggu, contoh Su-Th (1..5) atau Mo-Su (2..1)
                        if (hariIni >= dari || hariIni <= sampai) return true
                    }
                }
            } else if (KODE_HARI[b] == hariIni) {
                return true
            }
        }
        return false
    }
}
