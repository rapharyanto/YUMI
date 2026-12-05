package org.umn.yumi.data.repository

import org.umn.yumi.data.model.Restaurant

/**
 * Mencocokkan ucapan user dengan nama resto di database.
 *
 * - Nama dinormalisasi: huruf kecil, tanda baca dan apostrof dibuang.
 * - "Inti" nama = kata nama tanpa isi kurung dan tanpa kata umum/cabang.
 *   Contoh: "McDonald's (Rotunda/Bolsena)" -> [mcdonalds]
 *           "Kopi Kenangan SDC"            -> [kopi, kenangan]
 * - Resto cocok kalau separuh kata inti disebut user, atau kata inti terpanjang disebut.
 * - Toleransi salah ucap 1 huruf untuk kata panjang (misal "mcdonald" vs "mcdonalds").
 * - Penanda cabang (isi kurung, "SDC", "Ruko") hanya dipakai untuk urutan hasil.
 */
object RestoMatcher {

    private val KATA_UMUM = setOf(
        "restoran", "restaurant", "resto", "kedai", "warung", "cafe", "kafe",
        "dan", "the", "bu", "pak", "ruko", "sdc", "gading", "serpong", "cabang",
    )

    private val KATA_CABANG = setOf("sdc", "ruko", "gading", "serpong", "cabang")

    fun cari(pertanyaan: String, restos: List<Restaurant>, maksimal: Int = 8): List<Restaurant> {
        val ucapan = token(pertanyaan)
        if (ucapan.isEmpty()) return emptyList()
        val ucapanStr = ucapan.joinToString(" ")
        val kompak = ucapan.joinToString("")

        return restos.mapNotNull { r ->
            val inti = inti(r.name)
            if (inti.isEmpty()) return@mapNotNull null

            val kena = inti.count { cocok(it, ucapanStr, kompak) }
            val terpanjang = inti.maxBy { it.length }
            val lolos = kena >= (inti.size + 1) / 2 ||
                (terpanjang.length >= 5 && cocok(terpanjang, ucapanStr, kompak))
            if (!lolos) return@mapNotNull null

            val penanda = penanda(r.name).count { it in ucapan }
            Pair(r, kena * 10 + penanda)
        }.sortedByDescending { it.second }
            .map { it.first }
            .take(maksimal)
    }

    private fun inti(nama: String): List<String> {
        val bersih = token(nama.replace(Regex("\\(.*?\\)"), " "))
        val tanpaUmum = bersih.filter { it.length >= 3 && it !in KATA_UMUM }
        // Kalau semua kata tersaring (misal "Restoran A&W"), pakai kata yang tersisa
        return tanpaUmum.ifEmpty { bersih.filter { it.length >= 2 } }
    }

    private fun penanda(nama: String): List<String> {
        val isiKurung = Regex("\\((.*?)\\)").findAll(nama)
            .flatMap { token(it.groupValues[1]).asSequence() }
            .toList()
        val kataCabang = token(nama).filter { it in KATA_CABANG }
        return isiKurung + kataCabang
    }

    private fun cocok(inti: String, ucapanStr: String, kompak: String): Boolean {
        if (kompak.contains(inti)) return true
        if (ucapanStr.split(" ").any { mirip(inti, it) }) return true
        return adaJendela(inti, kompak)
    }

    private fun mirip(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.length < 5 || b.length < 4) return false
        return jarakEdit(a, b) <= 1
    }

    /** Cek apakah kata inti mirip dengan potongan ucapan tanpa spasi, misal "mc donald" -> "mcdonald". */
    private fun adaJendela(inti: String, kompak: String): Boolean {
        // Kata pendek wajib cocok persis / per-token. Tanpa guard ini, jendela
        // 4-6 huruf + toleransi 1 huruf bikin "angke" cocok dengan "angme"
        // di dalam ucapan "padang merdeka", lalu resto lain ikut terbuang.
        if (inti.length < 6) return false
        for (len in inti.length - 1..inti.length + 1) {
            if (len < 4 || len > kompak.length) continue
            for (s in 0..kompak.length - len) {
                if (mirip(inti, kompak.substring(s, s + len))) return true
            }
        }
        return false
    }

    private fun jarakEdit(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val biaya = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + biaya)
                prev = temp
            }
        }
        return dp[b.length]
    }

    private fun token(teks: String): List<String> =
        teks.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .split(" ")
            .filter { it.isNotEmpty() }
}