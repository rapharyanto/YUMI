package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.umn.yumi.data.model.JamBuka
import java.util.Calendar

/**
 * Menguji teks status yang dipakai sheet detail resto di Peta
 * ("Buka · Tutup 22.00" / "Tutup · Buka 08.00").
 */
class JamBukaStatusTest {

    /** 5 Januari 2026 = Senin, supaya hasil tidak bergantung hari saat test jalan. */
    private fun waktu(hari: Int, jam: Int, menit: Int = 0): Calendar =
        Calendar.getInstance().apply {
            clear()
            val offset = (hari - Calendar.MONDAY + 7) % 7
            set(2026, Calendar.JANUARY, 5 + offset, jam, menit, 0)
        }

    @Test
    fun `jam buka tidak dikenal menghasilkan null`() {
        assertNull(JamBuka.teksStatus("", waktu(Calendar.MONDAY, 10)))
        assertNull(JamBuka.teksStatus("tutup", waktu(Calendar.MONDAY, 10)))
    }

    @Test
    fun `24 7 tampil sebagai buka 24 jam`() {
        assertEquals("Buka · 24 jam", JamBuka.teksStatus("24/7", waktu(Calendar.MONDAY, 3)))
    }

    @Test
    fun `sedang buka menampilkan jam tutup`() {
        val aturan = "Mo-Su 07:00-21:00"
        assertEquals("Buka · Tutup 21.00", JamBuka.teksStatus(aturan, waktu(Calendar.WEDNESDAY, 12)))
    }

    @Test
    fun `sedang tutup menampilkan jam buka berikutnya`() {
        val aturan = "Mo-Su 07:00-21:00"
        assertEquals("Tutup · Buka 07.00", JamBuka.teksStatus(aturan, waktu(Calendar.WEDNESDAY, 5)))
    }

    @Test
    fun `lewat tengah malam tetap melaporkan jam tutup`() {
        // 18:00-02:00, sekarang 23:30 -> masih buka, tutup 02.00
        assertEquals("Buka · Tutup 02.00", JamBuka.teksStatus("Mo-Su 18:00-02:00", waktu(Calendar.FRIDAY, 23, 30)))
    }

    @Test
    fun `dua sesi memilih jam buka berikutnya dengan benar`() {
        val aturan = "Mo-Su 10:00-14:00, Mo-Su 17:00-22:00"
        // jam 15:00 = jeda -> buka lagi 17.00
        assertEquals("Tutup · Buka 17.00", JamBuka.teksStatus(aturan, waktu(Calendar.TUESDAY, 15)))
        // jam 18:00 = sesi kedua -> tutup 22.00
        assertEquals("Buka · Tutup 22.00", JamBuka.teksStatus(aturan, waktu(Calendar.TUESDAY, 18)))
    }

    @Test
    fun `hari yang tidak dilayani dianggap tutup tanpa jam buka`() {
        // Hanya Sabtu-Minggu, sekarang hari Rabu.
        assertEquals("Tutup", JamBuka.teksStatus("Sa-Su 10:00-22:00", waktu(Calendar.WEDNESDAY, 12)))
    }

    @Test
    fun `lewat jam buka terakhir memakai jadwal besok`() {
        // Minggu 23.59: "Su-Th 10:00-23:00" sudah tutup, besok Senin buka 10.00.
        val aturan = "Su-Th 10:00-23:00, Fr,Sa 10:00-24:00"
        assertEquals(
            "Tutup · Buka 10.00 besok",
            JamBuka.teksStatus(aturan, waktu(Calendar.SUNDAY, 23, 59)),
        )
    }
}
