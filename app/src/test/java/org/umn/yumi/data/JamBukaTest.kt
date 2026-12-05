package org.umn.yumi.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.JamBuka
import java.util.Calendar

/**
 * Menguji parser kolom `opening_hours` (format OpenStreetMap) yang dipakai
 * untuk badge BUKA / TUTUP di kartu rekomendasi Voice AI.
 */
class JamBukaTest {

    /**
     * Tanggal tetap supaya hasil test tidak bergantung pada hari saat dijalankan.
     * 5 Januari 2026 = Senin, jadi offset hari dihitung dari situ.
     */
    private fun waktu(hari: Int, jam: Int, menit: Int = 0): Calendar =
        Calendar.getInstance().apply {
            clear()
            val offset = (hari - Calendar.MONDAY + 7) % 7
            set(2026, Calendar.JANUARY, 5 + offset, jam, menit, 0)
        }

    @Test
    fun `24 7 selalu buka`() {
        assertTrue(JamBuka.sedangBuka("24/7", waktu(Calendar.MONDAY, 3)) == true)
        assertTrue(JamBuka.sedangBuka("24/7", waktu(Calendar.SUNDAY, 23)) == true)
    }

    @Test
    fun `rentang hari dan jam sederhana`() {
        val aturan = "Mo-Su 07:00-21:00"
        assertTrue(JamBuka.sedangBuka(aturan, waktu(Calendar.WEDNESDAY, 12)) == true)
        assertFalse(JamBuka.sedangBuka(aturan, waktu(Calendar.WEDNESDAY, 22)) == true)
        assertFalse(JamBuka.sedangBuka(aturan, waktu(Calendar.WEDNESDAY, 6)) == true)
    }

    @Test
    fun `aturan terpisah per hari`() {
        val aturan = "Su-Th 10:00-23:00, Fr,Sa 10:00-24:00"
        // Senin 23:30 sudah tutup (aturan Su-Th berakhir 23:00)
        assertFalse(JamBuka.sedangBuka(aturan, waktu(Calendar.MONDAY, 23, 30)) == true)
        // Jumat 23:30 masih buka (aturan Fr,Sa sampai 24:00)
        assertTrue(JamBuka.sedangBuka(aturan, waktu(Calendar.FRIDAY, 23, 30)) == true)
        assertTrue(JamBuka.sedangBuka(aturan, waktu(Calendar.SATURDAY, 10, 30)) == true)
    }

    @Test
    fun `jam yang lewat tengah malam`() {
        val aturan = "Mo-Su 18:00-02:00"
        assertTrue(JamBuka.sedangBuka(aturan, waktu(Calendar.TUESDAY, 1)) == true)
        assertFalse(JamBuka.sedangBuka(aturan, waktu(Calendar.TUESDAY, 12)) == true)
    }

    @Test
    fun `format tidak dikenal menghasilkan null`() {
        assertNull(JamBuka.sedangBuka(null))
        assertNull(JamBuka.sedangBuka(""))
        assertNull(JamBuka.sedangBuka("buka terus"))
    }
}
