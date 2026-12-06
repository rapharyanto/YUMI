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

    /**
     * Teks status siap tampil untuk sheet detail resto, mis. "Buka · Tutup 22.00"
     * atau "Tutup · Buka 08.00".
     *
     * Null kalau `opening_hours` tidak bisa dibaca, supaya UI memilih tidak
     * menampilkan apa pun daripada menampilkan info salah.
     */
    fun teksStatus(openingHours: String?, sekarang: Calendar = Calendar.getInstance()): String? {
        val buka = sedangBuka(openingHours, sekarang) ?: return null
        val teks = openingHours!!.trim()
        if (teks.contains("24/7")) return "Buka · 24 jam"

        val hariIni = sekarang.get(Calendar.DAY_OF_WEEK)
        val menitSekarang = sekarang.get(Calendar.HOUR_OF_DAY) * 60 + sekarang.get(Calendar.MINUTE)

        // Semua aturan yang berlaku hari ini, dalam satuan menit.
        val aturanHariIni = aturanHari(teks, hariIni)
        if (aturanHariIni.isEmpty()) return if (buka) "Buka" else "Tutup"

        if (buka) {
            // Aturan yang sedang berjalan -> tampilkan jam tutupnya.
            val aktif = aturanHariIni.firstOrNull { a ->
                if (a.selesai >= a.mulai) menitSekarang in a.mulai until a.selesai
                else menitSekarang >= a.mulai || menitSekarang < a.selesai
            }
            return if (aktif != null) "Buka · Tutup ${aktif.teksSelesai}" else "Buka"
        }

        // Sedang tutup -> jam buka berikutnya hari ini (kalau masih ada).
        val berikutnya = aturanHariIni.filter { it.mulai > menitSekarang }.minByOrNull { it.mulai }
        if (berikutnya != null) return "Tutup · Buka ${berikutnya.teksMulai}"

        // Sudah lewat jam buka terakhir hari ini -> pakai jadwal besok.
        val besok = (sekarang.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val aturanBesok = aturanHari(teks, besok.get(Calendar.DAY_OF_WEEK)).minByOrNull { it.mulai }
        return if (aturanBesok != null) {
            "Tutup · Buka ${aturanBesok.teksMulai} besok"
        } else {
            "Tutup"
        }
    }

    /** Semua aturan jam buka yang berlaku pada [hari] tertentu. */
    private fun aturanHari(teks: String, hari: Int): List<Aturan> =
        POLA.findAll(teks).mapNotNull { m ->
            val b = m.destructured
            if (!hariCocok(b.component1(), hari)) return@mapNotNull null
            Aturan(
                mulai = b.component2().toInt() * 60 + b.component3().toInt(),
                selesai = b.component4().toInt() * 60 + b.component5().toInt(),
                teksMulai = jamTeks(b.component2(), b.component3()),
                teksSelesai = jamTeks(b.component4(), b.component5()),
            )
        }.toList()

    private data class Aturan(
        val mulai: Int,
        val selesai: Int,
        val teksMulai: String,
        val teksSelesai: String,
    )

    /** "8" + "00" -> "08.00" (gaya jam Indonesia, bukan 08:00). */
    private fun jamTeks(jam: String, menit: String): String =
        jam.toInt().toString().padStart(2, '0') + "." + menit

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
