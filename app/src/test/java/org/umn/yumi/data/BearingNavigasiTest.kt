package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.umn.yumi.data.repository.hitungBearing

/**
 * Menguji perhitungan arah hadap (bearing) yang dipakai layar navigasi FASE 2
 * untuk memutar peta supaya arah jalan selalu menghadap ke atas.
 */
class BearingNavigasiTest {

    @Test
    fun `arah utara menghasilkan 0 derajat`() {
        assertEquals(0f, hitungBearing(0.0, 0.0, 1.0, 0.0), 0.5f)
    }

    @Test
    fun `arah timur menghasilkan 90 derajat`() {
        assertEquals(90f, hitungBearing(0.0, 0.0, 0.0, 1.0), 0.5f)
    }

    @Test
    fun `arah selatan menghasilkan 180 derajat`() {
        assertEquals(180f, hitungBearing(0.0, 0.0, -1.0, 0.0), 0.5f)
    }

    @Test
    fun `arah barat menghasilkan 270 derajat`() {
        assertEquals(270f, hitungBearing(0.0, 0.0, 0.0, -1.0), 0.5f)
    }

    @Test
    fun `bearing selalu di rentang 0 sampai 360`() {
        val uji = listOf(
            hitungBearing(-6.2562, 106.6186, -6.24221, 106.632674),
            hitungBearing(-6.24221, 106.632674, -6.2562, 106.6186),
            hitungBearing(-6.1754, 106.8272, -6.2562, 106.6186),
        )
        uji.forEach { b ->
            assertEquals("bearing $b di luar rentang", true, b >= 0f && b < 360f)
        }
    }

    @Test
    fun `arah UMN ke Kopi Kenangan memang ke timur laut`() {
        // Tujuan ada di utara-timur dari titik awal, jadi 0 < bearing < 90.
        val b = hitungBearing(-6.2562, 106.6186, -6.24221, 106.632674)
        assertEquals("bearing harus di kuadran timur laut, dapat $b", true, b > 0f && b < 90f)
    }
}
