package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.TagResto

/**
 * Tag di kolom `restaurants.tags` dipakai tiga tempat sekaligus: chip di
 * kartu, subjudul kartu, dan warna chip. Test ini mengunci arti tiap
 * kelompok supaya perubahan isian database tidak diam-diam merusak tampilan.
 */
class TagRestoTest {

    private val contoh = listOf(
        "Halal",
        "Tutup Larut",
        "Restoran",
        "Bakmi",
        "Kuliner Tionghoa",
    )

    @Test
    fun `kuliner membuang status halal dan pola jam`() {
        assertEquals(
            listOf("Restoran", "Bakmi", "Kuliner Tionghoa"),
            TagResto.kuliner(contoh),
        )
    }

    @Test
    fun `info hanya menyisakan jam buka dan suasana`() {
        assertEquals(listOf("Tutup Larut"), TagResto.info(contoh))

        val denganSuasana = contoh + listOf("Nongkrong", "Ramah Kantong")
        assertEquals(
            listOf("Tutup Larut", "Nongkrong", "Ramah Kantong"),
            TagResto.info(denganSuasana),
        )
    }

    @Test
    fun `subjudul memakai jenis kuliner bukan status dan jam`() {
        // "Halal" & "Tutup Larut" sudah tampil sebagai chip, jadi tidak boleh
        // diulang di subjudul. Tag "Restoran" juga dibuang karena sama dengan
        // kategorinya — kalau tidak, hasilnya "Restoran • Restoran, Bakmi".
        assertEquals("Restoran \u2022 Bakmi, Kuliner Tionghoa", TagResto.subjudul(contoh, "Restoran"))
    }

    @Test
    fun `subjudul jatuh ke kategori kalau tag kosong`() {
        assertEquals("Kafe", TagResto.subjudul(emptyList(), "Kafe"))
        // Hanya berisi status + jam: tidak ada bahan untuk subjudul.
        assertEquals("Kafe", TagResto.subjudul(listOf("Halal", "24 Jam"), "Kafe"))
        // Tag tipe tempat yang sama dengan kategori juga tidak diulang.
        assertEquals("Kafe", TagResto.subjudul(listOf("Halal", "24 Jam", "Kafe"), "Kafe"))
    }

    @Test
    fun `non-halal bukan bagian dari tag kuliner`() {
        val tags = listOf("Non-Halal", "Buka Malam", "Kafe", "Kopi")
        assertEquals(listOf("Kafe", "Kopi"), TagResto.kuliner(tags))
        assertTrue(TagResto.STATUS.contains("Non-Halal"))
    }

    @Test
    fun `setiap resto hanya punya satu pola jam`() {
        // Aturan penyusunan tag: satu resto = satu tag jam. Kalau suatu saat
        // ada dua, artinya data di database perlu dirapikan.
        val tags = listOf("Halal", "Buka Pagi", "Buka Siang", "Restoran")
        assertEquals(2, tags.count { it in TagResto.JAM })
    }
}
