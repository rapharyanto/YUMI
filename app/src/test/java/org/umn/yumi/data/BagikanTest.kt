package org.umn.yumi.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.keDetail
import org.umn.yumi.data.repository.Bagikan

class BagikanTest {

    private val contoh = Restaurant(
        id = 46,
        name = "Payakumbuah",
        category = "Restoran",
        priceMin = 40000,
        priceMax = 95000,
        openingHours = "Su-Th 10:00-23:00, Fr,Sa 10:00-24:00",
        location = "Kavling Komersial Soekarno, Gading Serpong",
        address = "Jl. Ir H Soekarno No.7 Lot 7, Cihuni, Tangerang",
        isHalal = true,
        rating = 5.0,
        lat = -6.263631,
        lng = 106.630272,
    )

    @Test
    fun `teks share resto memakai link Google Maps valid dan tidak memakai domain mati yumi_app`() {
        val teks = Bagikan.teks(contoh)

        assertFalse("Tidak boleh mengandung domain mati yumi.app", teks.contains("yumi.app"))
        assertTrue(teks.contains("Payakumbuah"))
        assertTrue(teks.contains("Halal"))
        assertTrue(teks.contains("Rp40.000 - Rp95.000"))
        assertTrue(teks.contains("https://www.google.com/maps/search/?api=1&query="))
        assertTrue(teks.contains("-6.263631"))
        assertTrue(teks.contains("106.630272"))
    }

    @Test
    fun `teks share dari RestoDetailData menyertakan koordinat Google Maps`() {
        val detail = contoh.keDetail(-6.2562, 106.6186)
        val teks = Bagikan.teks(detail)

        assertFalse(teks.contains("yumi.app"))
        assertTrue(teks.contains("Payakumbuah"))
        assertTrue(teks.contains("https://www.google.com/maps/search/?api=1&query="))
        assertTrue(teks.contains("-6.263631"))
    }

    @Test
    fun `teks share fallback by id tidak pernah menghasilkan link Not Found`() {
        val teks = Bagikan.teks("Resto Baru", 9999)

        assertFalse(teks.contains("yumi.app"))
        assertTrue(teks.contains("Resto Baru"))
        assertTrue(teks.contains("https://www.google.com/maps/search/?api=1&query="))
    }
}
