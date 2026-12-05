package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.umn.yumi.data.model.jamBukaManusia

/** Jam buka format OSM diubah jadi kalimat yang enak dibaca di halaman detail. */
class JamBukaManusiaTest {

    @Test
    fun `setiap hari`() {
        assertEquals("Setiap hari 08.00-22.00", jamBukaManusia("Mo-Su 08:00-22:00"))
    }

    @Test
    fun `hari terpisah`() {
        assertEquals("Jum,Sab 10.00-24.00", jamBukaManusia("Fr,Sa 10:00-24:00"))
    }

    @Test
    fun `dua aturan hari`() {
        assertEquals(
            "Min-Kam 10.00-23.00, Jum,Sab 10.00-24.00",
            jamBukaManusia("Su-Th 10:00-23:00, Fr,Sa 10:00-24:00")
        )
    }

    @Test
    fun `hari libur PH`() {
        assertEquals("Setiap hari & hari libur 10.00-21.00", jamBukaManusia("Mo-Su,PH 10:00-21:00"))
    }

    @Test
    fun `24 jam dan kosong`() {
        assertEquals("Setiap hari 24 jam", jamBukaManusia("24/7"))
        assertEquals("Belum ada data jam buka", jamBukaManusia(""))
    }
}
