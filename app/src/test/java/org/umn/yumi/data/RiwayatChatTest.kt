package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.umn.yumi.data.repository.RiwayatChat

/**
 * Menguji penyimpan riwayat percakapan Voice AI.
 *
 * Riwayat ini yang membuat layar Voice AI bisa menampilkan seluruh percakapan
 * dari awal (seperti aplikasi chat), bukan hanya dua pesan terakhir.
 */
class RiwayatChatTest {

    @Before
    fun bersihkan() {
        RiwayatChat.kosongkan()
    }

    @Test
    fun `pesan tersimpan sesuai urutan kirim`() {
        RiwayatChat.tambah(dariUser = true, teks = "mau makan pedas")
        RiwayatChat.tambah(dariUser = false, teks = "Saya sarankan Waroeng SS")
        RiwayatChat.tambah(dariUser = true, teks = "yang dekat saja")
        RiwayatChat.tambah(dariUser = false, teks = "Oke, Waroeng SS berjarak 800 meter")

        val semua = RiwayatChat.semua()
        assertEquals(4, semua.size)
        assertEquals(listOf(true, false, true, false), semua.map { it.dariUser })
        assertEquals("mau makan pedas", semua.first().teks)
        assertEquals("Oke, Waroeng SS berjarak 800 meter", semua.last().teks)
    }

    @Test
    fun `setiap pesan punya id unik dan bertambah`() {
        val a = RiwayatChat.tambah(dariUser = true, teks = "satu")
        val b = RiwayatChat.tambah(dariUser = false, teks = "dua")
        val c = RiwayatChat.tambah(dariUser = true, teks = "tiga")

        assertNotEquals(a.id, b.id)
        assertNotEquals(b.id, c.id)
        assertTrue(a.id < b.id && b.id < c.id)
    }

    @Test
    fun `pesan galat ditandai`() {
        RiwayatChat.tambah(dariUser = false, teks = "Gemini HTTP 429", galat = true)
        val pesan = RiwayatChat.semua().single()
        assertTrue(pesan.galat)
        assertEquals(false, pesan.dariUser)
    }

    @Test
    fun `kosongkan menghapus seluruh riwayat`() {
        RiwayatChat.tambah(dariUser = true, teks = "halo")
        RiwayatChat.tambah(dariUser = false, teks = "hai")
        RiwayatChat.kosongkan()
        assertTrue(RiwayatChat.semua().isEmpty())
    }
}
