package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.FotoResto

/**
 * Foto Gedung & Foto Menu Populer.
 *
 * Yang dikunci di sini adalah aturan yang bikin tampilan konsisten:
 * 1. Kelima slot foto menu SELALU terisi — berapa pun isi kolom `menu_foto`.
 * 2. Urutan dari database dipakai apa adanya, karena foto ke-1 dan ke-2 juga
 *    tampil di halaman Peta.
 * 3. Foto Gedung memilih URL database lebih dulu, baru drawable lokal.
 */
class FotoRestoTest {

    private val url = listOf(
        "https://contoh/1.jpg",
        "https://contoh/2.jpg",
        "https://contoh/3.jpg",
        "https://contoh/4.jpg",
        "https://contoh/5.jpg",
    )

    @Test
    fun `menu selalu berisi lima foto walau database kosong`() {
        val hasil = FotoResto.menu(id = 7, nama = "Bakso Pak Kumis", urls = null)
        assertEquals(FotoResto.JUMLAH_MENU, hasil.size)
        // Tidak boleh ada foto yang dobel dalam satu resto.
        assertEquals(hasil.size, hasil.toSet().size)
    }

    @Test
    fun `menu memakai urutan dari database apa adanya`() {
        val hasil = FotoResto.menu(id = 1, nama = "Kopi Kenangan", urls = url)
        assertEquals(url, hasil)
    }

    @Test
    fun `menu mengambil lima pertama kalau database kelebihan`() {
        val kebanyakan = url + listOf("https://contoh/6.jpg", "https://contoh/7.jpg")
        val hasil = FotoResto.menu(id = 1, nama = "Kopi Kenangan", urls = kebanyakan)
        assertEquals(url, hasil)
    }

    @Test
    fun `menu melengkapi sendiri kalau database baru terisi sebagian`() {
        val sebagian = listOf("https://contoh/a.jpg", "https://contoh/b.jpg")
        val hasil = FotoResto.menu(id = 3, nama = "Warton", urls = sebagian)

        assertEquals(FotoResto.JUMLAH_MENU, hasil.size)
        // Dua URL dari database harus tetap di depan, karena dipakai di Peta.
        assertEquals(sebagian, hasil.take(2))
    }

    @Test
    fun `menu membuang isian kosong dari database`() {
        val kotor = listOf("https://contoh/a.jpg", "  ", "", "https://contoh/b.jpg")
        val hasil = FotoResto.menu(id = 3, nama = "Warton", urls = kotor)

        assertEquals(FotoResto.JUMLAH_MENU, hasil.size)
        assertEquals("https://contoh/a.jpg", hasil[0])
        assertEquals("https://contoh/b.jpg", hasil[1])
    }

    @Test
    fun `menu stabil untuk resto yang sama`() {
        assertEquals(
            FotoResto.menu(9, "Sate Taichan", null),
            FotoResto.menu(9, "Sate Taichan", null),
        )
    }

    @Test
    fun `menu berbeda antar resto supaya tiap resto tidak seragam`() {
        assertNotEquals(
            FotoResto.menu(1, "Resto A", null),
            FotoResto.menu(2, "Resto A", null),
        )
    }

    @Test
    fun `dua foto peta adalah dua foto menu pertama`() {
        val menu = FotoResto.menu(id = 5, nama = "McDonald's", urls = url)
        val peta = FotoResto.menuPeta(id = 5, nama = "McDonald's", urls = url)

        assertEquals(FotoResto.JUMLAH_MENU_PETA, peta.size)
        assertEquals(menu.take(FotoResto.JUMLAH_MENU_PETA), peta)
        assertEquals("https://contoh/1.jpg", peta[0])
        assertEquals("https://contoh/2.jpg", peta[1])
    }

    @Test
    fun `foto gedung memakai url database lebih dulu`() {
        val model = FotoResto.gedung(
            id = 1,
            nama = "Kopi Kenangan",
            kategori = "Kedai Kopi",
            url = "https://contoh/gedung.jpg",
            lokal = 123,
        )
        assertEquals("https://contoh/gedung.jpg", model)
    }

    @Test
    fun `foto gedung membuang url kosong lalu pakai drawable lokal`() {
        val model = FotoResto.gedung(
            id = 1,
            nama = "Resto Tanpa Foto",
            kategori = "",
            url = "   ",
            lokal = 456,
        )
        assertEquals(456, model)
    }

    @Test
    fun `foto gedung selalu ada walau semua sumber kosong`() {
        // Tidak boleh null: setiap slot foto di layar harus terisi sesuatu.
        val model = FotoResto.gedung(id = 64, nama = "Resto Baru", kategori = "")
        assertTrue(model is Int)
    }

    // ------------------------------------------------------------ menu populer

    private fun url(namaBerkas: String) =
        "https://contoh.supabase.co/storage/v1/object/public/restaurants/menu/Angke/" + namaBerkas

    @Test
    fun `nama menu diambil dari nama file foto`() {
        val item = FotoResto.itemMenu(listOf(url("Babi%20Hong.jpg")))
        assertEquals(1, item.size)
        assertEquals("Babi Hong", item[0].nama)
        assertEquals(1, item[0].nomor)
    }

    @Test
    fun `nama menu dari file huruf kecil dirapikan`() {
        val item = FotoResto.itemMenu(listOf(url("kopi%20kenangan%20mantan.jpg")))
        assertEquals("Kopi Kenangan Mantan", item[0].nama)
    }

    @Test
    fun `harga diambil dari tanda di nama file kalau ada`() {
        val item = FotoResto.itemMenu(listOf(url("Aglio%20E%20Olio%20Tuna%20%2885K%29.jpg")))
        // Penanda "(85K)" dipakai sebagai harga dan dibuang dari nama.
        assertEquals("Aglio E Olio Tuna", item[0].nama)
        assertEquals("Rp 85.000", item[0].harga)
    }

    @Test
    fun `harga diperkirakan dari kata kunci nama menu`() {
        assertEquals(22_000, FotoResto.hargaPerkiraan("americano"))
        assertEquals(390_000, FotoResto.hargaPerkiraan("Rib Eye MB (390K)"))
        assertEquals(30_000, FotoResto.hargaPerkiraan("Cingkong Kepiting"))
    }

    @Test
    fun `menu berlabel paket dihargai lebih tinggi dari menu satuan`() {
        val satuan = FotoResto.hargaPerkiraan("Ayam Goreng")
        val paket = FotoResto.hargaPerkiraan("Paket Nasi Ayam Goreng")
        assertTrue("paket harus lebih mahal dari satuan", paket > satuan)
    }

    @Test
    fun `daftar menu kosong kalau resto belum punya foto menu`() {
        // Bukan lima kartu nama karangan: kalau datanya tidak ada, list kosong.
        assertTrue(FotoResto.itemMenu(null).isEmpty())
        assertTrue(FotoResto.itemMenu(emptyList()).isEmpty())
    }

    @Test
    fun `daftar menu mengikuti urutan database`() {
        val urls = listOf(url("Babi%20Hong.jpg"), url("Sapi%20Cah%20Kailan.jpg"))
        val item = FotoResto.itemMenu(urls)
        assertEquals(listOf("Babi Hong", "Sapi Cah Kailan"), item.map { it.nama })
        assertEquals(listOf(1, 2), item.map { it.nomor })
    }
}
