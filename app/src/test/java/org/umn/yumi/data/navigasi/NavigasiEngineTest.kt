package org.umn.yumi.data.navigasi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.osmdroid.util.GeoPoint
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.repository.Arahan
import org.umn.yumi.data.repository.JenisManuver
import org.umn.yumi.data.repository.RuteHasil

/**
 * Menguji mesin navigasi FASE 2 tanpa Android sama sekali.
 *
 * Rute uji dibentuk dari titik-titik di sekitar khatulistiwa supaya angka
 * derajat mudah dibaca: 0,001° ≈ 111 m.
 */
class NavigasiEngineTest {

    // ---------------------------------------------------------------- rute uji

    /** Belokan tajam: timur 222 m, lalu utara 222 m. */
    private fun ruteSiku(): RuteHasil {
        val p0 = GeoPoint(0.0, 0.0)
        val p1 = GeoPoint(0.0, 0.002)   // timur ±222 m  (belokan kiri)
        val p2 = GeoPoint(0.002, 0.002) // utara  ±222 m  (tujuan)
        return RuteHasil(
            titik = listOf(p0, p1, p2),
            jarakMeter = 445.0,
            arahan = listOf(
                Arahan(JenisManuver.BELOK_KIRI, "Jalan Melengkung", 222.0, p1, "belok kiri"),
                Arahan(JenisManuver.TIBA, "", 0.0, p2, "sampai"),
            ),
            namaJalan = listOf("Jalan Melengkung"),
            dariServer = true,
            durasiDetik = 300.0,
        )
    }

    /**
     * Rute yang jalannya MELENGKUNG (ada titik bentuk di tengah), dengan
     * belokan di ujungnya. Ini kasus nyata di jalan sungguhan: jarak
     * sepanjang rute jauh lebih panjang daripada garis lurus ke belokan.
     */
    private fun ruteMelengkung(): RuteHasil {
        val p0 = GeoPoint(0.0, 0.0)
        val tikungan = GeoPoint(0.0005, 0.001) // jalan memutar ke utara
        val p1 = GeoPoint(0.0, 0.002)          // belokan di ujung jalan
        val p2 = GeoPoint(0.002, 0.002)        // tujuan
        return RuteHasil(
            titik = listOf(p0, tikungan, p1, p2),
            jarakMeter = 500.0,
            arahan = listOf(
                Arahan(JenisManuver.BELOK_KIRI, "Jalan Berkelok", 0.0, p1, "belok kiri"),
                Arahan(JenisManuver.TIBA, "", 0.0, p2, "sampai"),
            ),
            namaJalan = listOf("Jalan Berkelok"),
            dariServer = true,
            durasiDetik = 400.0,
        )
    }

    // ------------------------------------------------------------- proyeksi

    @Test
    fun `posisi tepat di atas rute menghasilkan jarak keluar nol`() {
        val mesin = NavigasiEngine(ruteSiku(), TransportMode.WALK)
        val k = mesin.perbarui(0.0, 0.001) // tengah segmen pertama

        assertEquals(0.0, k.keluarRuteMeter, 1.0)
        // Setengah dari ±222 m.
        assertEquals(111.0, k.titik.sMeter, 3.0)
    }

    @Test
    fun `jarak ke belokan dihitung sepanjang rute bukan garis lurus`() {
        val mesin = NavigasiEngine(ruteMelengkung(), TransportMode.WALK)
        val k = mesin.perbarui(0.0, 0.0)

        val lurusKeBelokan = Geometri.jarakMeter(0.0, 0.0, 0.0, 0.002)
        // Rute berkelok pasti lebih panjang daripada garis lurus.
        assertTrue(
            "jarak sepanjang rute (${k.jarakKeBelokanMeter}) harus > garis lurus ($lurusKeBelokan)",
            k.jarakKeBelokanMeter > lurusKeBelokan + 20.0,
        )
        // Belokan bukan tujuan akhir, jadi sisa perjalanan harus lebih jauh.
        assertTrue(k.jarakSisaMeter > k.jarakKeBelokanMeter)
    }

    @Test
    fun `progres tidak mundur walau GPS meleset ke belakang`() {
        val mesin = NavigasiEngine(ruteSiku(), TransportMode.WALK)
        val maju = mesin.perbarui(0.0, 0.001)
        val sMaju = maju.titik.sMeter

        // GPS meleset 15 m ke belakang — progres harus tetap.
        val mundur = mesin.perbarui(0.0, 0.00086)
        assertEquals(sMaju, mundur.titik.sMeter, 0.001)
    }

    @Test
    fun `belokan berikutnya maju setelah user melewati belokan`() {
        val mesin = NavigasiEngine(ruteSiku(), TransportMode.WALK)

        val sebelum = mesin.perbarui(0.0, 0.0015)
        assertEquals(0, sebelum.indeksBelokan)

        // Sudah masuk segmen kedua (utara), jadi belokan pertama terlewati.
        val sesudah = mesin.perbarui(0.0005, 0.002)
        assertEquals(1, sesudah.indeksBelokan)
        assertTrue(sesudah.gantiBelokan)
    }

    @Test
    fun `keluar jalur baru memicu rute ulang setelah tiga pembacaan`() {
        val mesin = NavigasiEngine(ruteSiku(), TransportMode.WALK)

        mesin.perbarui(0.0, 0.001)
        assertTrue(!mesin.perluRuteUlang)

        // 200 m ke utara dari garis rute.
        mesin.perbarui(0.0018, 0.001)
        assertTrue("satu bacaan belum cukup", !mesin.perluRuteUlang)
        mesin.perbarui(0.0018, 0.001)
        mesin.perbarui(0.0018, 0.001)
        assertTrue("tiga bacaan berturut-turut harus memicu reroute", mesin.perluRuteUlang)
    }

    @Test
    fun `sampai tujuan ditandai tiba`() {
        val mesin = NavigasiEngine(ruteSiku(), TransportMode.WALK)
        mesin.perbarui(0.0, 0.001)
        val akhir = mesin.perbarui(0.002, 0.002)
        assertTrue(akhir.tiba)
        assertEquals(1f, akhir.progres, 0.02f)
    }

    @Test
    fun `potongan rute tersisa dimulai dari posisi user`() {
        val mesin = NavigasiEngine(ruteSiku(), TransportMode.WALK)
        mesin.perbarui(0.0, 0.001)

        val tersisa = mesin.bagianTersisa()
        assertEquals(0.0, tersisa.first().latitude, 0.0002)
        assertEquals(0.001, tersisa.first().longitude, 0.0005)
        // Titik tujuan tetap jadi titik terakhir.
        assertEquals(0.002, tersisa.last().latitude, 1e-9)

        val dilalui = mesin.bagianDilalui()
        assertTrue(dilalui.size >= 2)
        assertEquals(0.0, dilalui.first().latitude, 1e-9)
    }

    @Test
    fun `arah rute mengikuti arah segmen yang sedang ditempuh`() {
        val mesin = NavigasiEngine(ruteSiku(), TransportMode.WALK)
        val diLegPertama = mesin.perbarui(0.0, 0.0005)
        // Leg pertama mengarah ke timur = 90°.
        assertEquals(90f, diLegPertama.arahRute, 5f)

        val diLegKedua = mesin.perbarui(0.0005, 0.002)
        // Leg kedua mengarah ke utara = 0°.
        assertEquals(0f, diLegKedua.arahRute, 5f)
    }

    @Test
    fun `rute garis lurus cadangan tetap menghasilkan satu belokan`() {
        val p0 = GeoPoint(0.0, 0.0)
        val p1 = GeoPoint(0.0, 0.001)
        val rute = RuteHasil(
            titik = listOf(p0, p1),
            jarakMeter = 111.0,
            arahan = listOf(
                Arahan(JenisManuver.LURUS, "", 111.0, p1, "lurus"),
                Arahan(JenisManuver.TIBA, "", 0.0, p1, "sampai"),
            ),
            namaJalan = emptyList(),
            dariServer = false,
            durasiDetik = 90.0,
        )
        val mesin = NavigasiEngine(rute, TransportMode.WALK)
        assertTrue(mesin.belokan.isNotEmpty())
        assertTrue(mesin.perbarui(0.0, 0.0).jarakKeBelokanMeter > 0.0)
    }
}

/**
 * Arah hadap: GPS dipakai saat bergerak, kompas saat diam.
 */
class ArahHadapTest {

    @Test
    fun `saat bergerak cepat arah GPS yang dipakai`() {
        val (arah, sumber) = ArahHadap.gabung(
            arahGps = 120f,
            arahKompas = 300f,
            kecepatan = 5.0,
            arahRute = 0f,
            sebelumnya = null,
        )
        assertEquals(SumberArah.GPS, sumber)
        assertEquals(120f, arah, 0.01f)
    }

    @Test
    fun `saat diam kompas yang dipakai`() {
        val (arah, sumber) = ArahHadap.gabung(
            arahGps = 120f,
            arahKompas = 300f,
            kecepatan = 0.1,
            arahRute = 0f,
            sebelumnya = null,
        )
        assertEquals(SumberArah.KOMPAS, sumber)
        assertEquals(300f, arah, 0.01f)
    }

    @Test
    fun `tanpa kompas jatuh ke arah rute`() {
        val (_, sumber) = ArahHadap.gabung(
            arahGps = null,
            arahKompas = null,
            kecepatan = 0.0,
            arahRute = 45f,
            sebelumnya = null,
        )
        assertEquals(SumberArah.RUTE, sumber)
    }

    @Test
    fun `penghalusan melewati batas 360 derajat lewat jalur terpendek`() {
        // Dari 350° menuju 10° harus naik 20°, bukan turun 340°.
        val hasil = ArahHadap.haluskan(350f, 10f, 0.5f)
        assertEquals(0f, hasil, 1f)
    }

    @Test
    fun `selisih sudut selalu di rentang -180 sampai 180`() {
        assertEquals(20f, ArahHadap.selisih(350f, 10f), 0.01f)
        assertEquals(-20f, ArahHadap.selisih(10f, 350f), 0.01f)
        assertEquals(0f, ArahHadap.selisih(90f, 90f), 0.01f)
    }

    @Test
    fun `normalisasi mengembalikan sudut ke 0 sampai 360`() {
        assertEquals(350f, ArahHadap.normalisasi(-10f), 0.01f)
        assertEquals(10f, ArahHadap.normalisasi(370f), 0.01f)
        assertEquals(0f, ArahHadap.normalisasi(360f), 0.01f)
    }
}

/**
 * Pengumuman suara: tiap ambang jarak diucapkan sekali saja.
 */
class PengumumanTest {

    private val rute = RuteHasil(
        titik = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.02)),
        jarakMeter = 2226.0,
        arahan = listOf(
            Arahan(JenisManuver.BELOK_KANAN, "Jalan Suryo", 2226.0, GeoPoint(0.0, 0.02), "belok kanan"),
        ),
        namaJalan = listOf("Jalan Suryo"),
        dariServer = true,
        durasiDetik = 900.0,
    )

    /** Buat keadaan navigasi buatan pada jarak [jarak] meter dari belokan. */
    private fun kemajuanPada(jarak: Double, indeks: Int = 0): Kemajuan {
        val total = 2226.0
        return Kemajuan(
            titik = TitikRute(0.0, 0.0, total - jarak, 0.0, 0),
            indeksBelokan = indeks,
            jarakKeBelokanMeter = jarak,
            jarakSisaMeter = jarak,
            sisaDetik = 600.0,
            progres = 0.5f,
            keluarRuteMeter = 0.0,
            arahRute = 0f,
            tiba = false,
            gantiBelokan = false,
        )
    }

    @Test
    fun `ambang jarak diucapkan sekali saja`() {
        val p = Pengumuman(TransportMode.CAR)
        val daftar = listOf(Belokan(rute.arahan[0], 2226.0))

        val pertama = p.untuk(kemajuanPada(550.0), daftar)
        assertNotNull("harus mengumumkan saat 550 m dari belokan", pertama)

        val ulang = p.untuk(kemajuanPada(545.0), daftar)
        assertNull("tidak boleh mengulang di ambang yang sama", ulang)

        val berikutnya = p.untuk(kemajuanPada(240.0), daftar)
        assertNotNull("ambang 250 m harus diumumkan", berikutnya)
    }

    @Test
    fun `belokan yang sama diucapkan lagi setelah reset`() {
        val p = Pengumuman(TransportMode.CAR)
        val daftar = listOf(Belokan(rute.arahan[0], 2226.0))
        assertNotNull(p.untuk(kemajuanPada(550.0), daftar))
        p.reset()
        assertNotNull(p.untuk(kemajuanPada(550.0), daftar))
    }
}

/**
 * Geometri dasar yang dipakai mesin navigasi.
 */
class GeometriNavigasiTest {

    @Test
    fun `proyeksi ke segmen menjepit di ujung segmen`() {
        // Titik jauh di luar ujung B harus diproyeksikan ke B, bukan ke
        // perpanjangan garisnya.
        val hasil = Geometri.proyeksiKeSegmen(
            pLat = 0.0, pLng = 0.003,
            aLat = 0.0, aLng = 0.0,
            bLat = 0.0, bLng = 0.001,
        )
        assertEquals(1.0, hasil.t, 1e-6)
        assertEquals(0.001, hasil.lng, 1e-9)
        assertEquals(222.0, hasil.jarakMeter, 3.0)
    }

    @Test
    fun `proyeksi ke tengah segmen menghasilkan jarak nol`() {
        val hasil = Geometri.proyeksiKeSegmen(
            pLat = 0.0, pLng = 0.0005,
            aLat = 0.0, aLng = 0.0,
            bLat = 0.0, bLng = 0.001,
        )
        assertEquals(0.5, hasil.t, 1e-6)
        assertEquals(0.0, hasil.jarakMeter, 0.01)
    }

    @Test
    fun `bearing empat mata angin`() {
        assertEquals(0f, Geometri.bearing(0.0, 0.0, 1.0, 0.0), 0.5f)
        assertEquals(90f, Geometri.bearing(0.0, 0.0, 0.0, 1.0), 0.5f)
        assertEquals(180f, Geometri.bearing(0.0, 0.0, -1.0, 0.0), 0.5f)
        assertEquals(270f, Geometri.bearing(0.0, 0.0, 0.0, -1.0), 0.5f)
    }

    @Test
    fun `format jarak untuk layar navigasi`() {
        assertEquals("Sekarang", formatJarakNavigasi(4.0))
        assertEquals("350 m", formatJarakNavigasi(347.0))
        assertEquals("1,2 km", formatJarakNavigasi(1234.0))
    }
}
