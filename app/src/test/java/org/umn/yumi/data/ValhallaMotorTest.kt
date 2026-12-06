package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.repository.JenisManuver
import org.umn.yumi.data.repository.dekodePolyline6
import org.umn.yumi.data.repository.jenisDariTipeValhalla

/**
 * Menguji jalur motor yang memakai Valhalla `motor_scooter`.
 *
 * Profil motor ini yang bikin rute motor BEDA dari mobil — mesinnya lain,
 * dan Valhalla paham tag motor di OSM (`motorcycle=yes/no`) serta menolak
 * jalan tol.
 */
class ValhallaMotorTest {

    // ---- pembongkaran polyline6 (bentuk jalan dari Valhalla) --------------

    @Test
    fun `polyline6 dibongkar jadi koordinat yang benar`() {
        // Titik acuan standar format polyline (dikalikan presisi 1e6).
        val titik = dekodePolyline6("_izlhA~rlgdF_{geC~ywl@_kwzCn`{nI")

        assertEquals(3, titik.size)
        assertEquals(38.5, titik[0].latitude, 1e-6)
        assertEquals(-120.2, titik[0].longitude, 1e-6)
        assertEquals(40.7, titik[1].latitude, 1e-6)
        assertEquals(-120.95, titik[1].longitude, 1e-6)
        assertEquals(43.252, titik[2].latitude, 1e-6)
        assertEquals(-126.453, titik[2].longitude, 1e-6)
    }

    @Test
    fun `polyline6 kosong menghasilkan daftar kosong`() {
        assertTrue(dekodePolyline6("").isEmpty())
    }

    // ---- pemetaan tipe manuver Valhalla ----------------------------------

    @Test
    fun `tipe manuver valhalla dipetakan sesuai enum resminya`() {
        assertEquals(JenisManuver.MULAI, jenisDariTipeValhalla(3))
        assertEquals(JenisManuver.TIBA, jenisDariTipeValhalla(5))
        assertEquals(JenisManuver.LURUS, jenisDariTipeValhalla(8))
        assertEquals(JenisManuver.AGAK_KANAN, jenisDariTipeValhalla(9))
        assertEquals(JenisManuver.BELOK_KANAN, jenisDariTipeValhalla(10))
        assertEquals(JenisManuver.TAJAM_KANAN, jenisDariTipeValhalla(11))
        assertEquals(JenisManuver.PUTAR_BALIK, jenisDariTipeValhalla(12))
        assertEquals(JenisManuver.PUTAR_BALIK, jenisDariTipeValhalla(13))
        assertEquals(JenisManuver.TAJAM_KIRI, jenisDariTipeValhalla(14))
        assertEquals(JenisManuver.BELOK_KIRI, jenisDariTipeValhalla(15))
        assertEquals(JenisManuver.AGAK_KIRI, jenisDariTipeValhalla(16))
        assertEquals(JenisManuver.AMBIL_JALAN, jenisDariTipeValhalla(18))
        assertEquals(JenisManuver.GABUNG, jenisDariTipeValhalla(25))
        assertEquals(JenisManuver.BUNDARAN, jenisDariTipeValhalla(26))
        assertEquals(JenisManuver.BUNDARAN, jenisDariTipeValhalla(27))
        assertEquals(JenisManuver.LAINNYA, jenisDariTipeValhalla(99))
    }

    @Test
    fun `urutan manuver asli dari server valhalla terbaca masuk akal`() {
        // Urutan `type` persis dari jawaban server untuk rute UMN -> Kopi
        // Kenangan dengan costing motor_scooter (15 manuver).
        val tipeAsli = listOf(3, 12, 15, 26, 27, 12, 15, 15, 10, 15, 15, 15, 15, 15, 5)
        val jenis = tipeAsli.map { jenisDariTipeValhalla(it) }

        assertEquals(JenisManuver.MULAI, jenis.first())
        assertEquals(JenisManuver.TIBA, jenis.last())
        assertEquals(2, jenis.count { it == JenisManuver.BUNDARAN })
        assertEquals(2, jenis.count { it == JenisManuver.PUTAR_BALIK })
        assertEquals(1, jenis.count { it == JenisManuver.BELOK_KANAN })
        assertEquals(0, jenis.count { it == JenisManuver.LAINNYA })
    }
}
