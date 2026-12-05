package org.umn.yumi.data

import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.repository.RestoMatcher

/**
 * Daftar nama di bawah diambil langsung dari tabel restaurants (Supabase).
 * Kalau nama di database berubah, daftar ini harus diperbarui.
 */
class RestoMatcherTest {

    private val nama = listOf(
        "Angke",
        "Ayam Gepuk Pak Gembus Downtown",
        "Babah Ramu",
        "Bakmi Along",
        "Bakmi Sedjuk",
        "Biggby Coffee",
        "Blue Stork",
        "Burger King",
        "Dec.",
        "Domino's",
        "Downtown Walk",
        "Dunkin' Donuts",
        "Für Himmel",
        "Hagokitchen - Medang",
        "Hakata Ikkousha",
        "Happy Puppy Karaoke",
        "Hey Beach",
        "Hokben",
        "Hong Kong Bay",
        "Ichi-San",
        "Imperial Kitchen",
        "Jovee's Social Haus",
        "Kantin Giant Kost - Curug Sangereng",
        "Kao Kao Mi",
        "Kawa Sushi",
        "KDRT Heritage (Kopitiam Djadoel Pak Erte) SDC",
        "Kedai Sambal Cobek Bu Yudhi",
        "KFC",
        "Koki",
        "Kopi Kenangan Ruko Bolsena",
        "Kopi Kenangan SDC",
        "Lawuhan Resto",
        "LiuJia Kitchen, Veggie Sushi & Haiso Coffee",
        "Logs and Pebbles",
        "Martabak Aro - Kelapa Dua",
        "Martabak Bangka",
        "McDonald's (SDC)",
        "McDonald's (Rotunda/Bolsena)",
        "Mister Donut",
        "Nasi Campur Afuk - Pakulonan Barat",
        "Ngikan Yuk Gading Serpong Ruko 7CS",
        "Obihiro Gading Serpong",
        "Padang Merdeka",
        "Pangsit Mie Palu",
        "Parison",
        "Payakumbuah",
        "PIKA Pilates & Cafe",
        "Pizza Hut",
        "Porky's",
        "Restoran A&W",
        "Ri Kitchen - Cluster Bohemia",
        "Richeese Factory",
        "RM. Ayam Kremes Bu Tjondro",
        "Roti Vien - Bakery & Coffee - Cihuni",
        "Salsa Food City",
        "Sate Pasar Lama (Non-Halal)",
        "Solaria SDC",
        "Starbucks",
        "Sushi Mentai",
        "Taco Bell",
        "Taman Santap Rumah Kayu",
        "Waroeng SS Spesial Sambal Gading Serpong",
        "Warung Sambel Damas",
        "Warung Senja",
    )

    private val semua: List<Restaurant> = nama.mapIndexed { i, n ->
        Restaurant(id = i + 1, name = n, category = "Restoran", openingHours = "", location = "", rating = 4.0)
    }

    /** Nama yang biasa diucapkan user: tanpa isi kurung, misal "McDonald's (SDC)" -> "McDonald's". */
    private fun tanpaKurung(n: String) =
        n.replace(Regex("""\(.*?\)"""), "").replace(Regex("""\s+"""), " ").trim()

    @Test
    fun `setiap resto di database terbaca dari nama yang diucapkan`() {
        val gagal = nama.filter { n ->
            RestoMatcher.cari(tanpaKurung(n), semua).none { it.name == n }
        }
        assertTrue("Tidak terbaca: $gagal", gagal.isEmpty())
    }

    @Test
    fun `kopi kenangan ruko bolsena terbaca`() {
        val hasil = RestoMatcher.cari("tolong arahkan saya ke kopi kenangan ruko bolsena sekarang", semua)
        assertTrue(hasil.any { it.name.startsWith("Kopi Kenangan") })
    }

    @Test
    fun `mcdonalds terbaca walau diucapkan beda`() {
        listOf("McDonald's", "mcdonald", "mc donald", "Mc Donalds").forEach { ucapan ->
            assertTrue("gagal: $ucapan", RestoMatcher.cari(ucapan, semua).any { it.name.startsWith("McDonald") })
        }
    }

    @Test
    fun `ucapan tanpa nama resto tidak cocok dengan apa pun`() {
        assertTrue(RestoMatcher.cari("xyzzy qwerty", semua).isEmpty())
    }

    /**
     * Regresi: dulu hanya nama persis yang diuji, sehingga resto yang ratingnya
     * rendah tetap tidak terbaca karena terpotong limit 30 di repository.
     */
    @Test
    fun `setiap resto terbaca dari berbagai variasi kalimat`() {
        val gagal = mutableListOf<String>()
        nama.forEach { n ->
            val tanpa = tanpaKurung(n)
            listOf(
                n,
                tanpa,
                n.lowercase(),
                "mau makan di $tanpa",
                "cari $tanpa",
                "arahkan saya ke $tanpa",
                "$tanpa dong",
            ).forEach { ucapan ->
                if (RestoMatcher.cari(ucapan, semua).none { it.name == n }) {
                    gagal += "'$ucapan' tidak menemukan '$n'"
                }
            }
        }
        assertTrue("Gagal:\n${gagal.joinToString("\n")}", gagal.isEmpty())
    }

    /**
     * Regresi: "angke" pernah cocok dengan potongan "angme" di ucapan
     * "padang merdeka" karena toleransi 1 huruf pada jendela 4-6 huruf.
     */
    @Test
    fun `padang merdeka tidak salah cocok ke Angke`() {
        val hasil = RestoMatcher.cari("padang merdeka", semua)
        assertTrue(
            "Angke ikut kecocokan: ${hasil.map { it.name }}",
            hasil.none { it.name == "Angke" },
        )
        assertTrue("Padang Merdeka tidak ketemu", hasil.any { it.name == "Padang Merdeka" })
    }

    /** Kalimat yang tidak menyebut nama resto harus menghasilkan daftar kosong. */
    @Test
    fun `kalimat netral tidak memicu kecocokan palsu`() {
        listOf(
            "mau makan enak",
            "lapar banget",
            "rekomendasi dong",
            "mau makan apa ya",
            "halo",
            "mie ayam terdekat",
            "budget 30 ribu",
        ).forEach { ucapan ->
            val hasil = RestoMatcher.cari(ucapan, semua)
            assertTrue("'$ucapan' malah cocok: ${hasil.map { it.name }}", hasil.isEmpty())
        }
    }

    /**
     * Regresi: jendela huruf pernah membuat "merdeka" cocok dengan potongan
     * "mterdeka" di ucapan "mie ayam terdekat", sehingga Padang Merdeka muncul
     * padahal tidak disebut sama sekali.
     */
    @Test
    fun `mie ayam terdekat tidak boleh cocok ke Padang Merdeka`() {
        val hasil = RestoMatcher.cari("mie ayam terdekat", semua)
        assertTrue("Ikut kecocokan: ${hasil.map { it.name }}", hasil.none { it.name == "Padang Merdeka" })
    }

    /** Speech-to-text sering memecah satu nama jadi dua kata. */
    @Test
    fun `nama yang terpecah dua kata tetap terbaca`() {
        listOf(
            "mc donald" to "McDonald",
            "mc donalds" to "McDonald",
            "mcdonalds" to "McDonald",
            "hok ben" to "Hokben",
            "kopi kenangan" to "Kopi Kenangan",
        ).forEach { (ucapan, harus) ->
            val hasil = RestoMatcher.cari(ucapan, semua)
            assertTrue(
                "'$ucapan' tidak menemukan $harus (dapat: ${hasil.map { it.name }})",
                hasil.any { it.name.startsWith(harus) },
            )
        }
    }
}
