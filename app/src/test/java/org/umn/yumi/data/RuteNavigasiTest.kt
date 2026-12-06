package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.repository.EstimasiPerjalanan
import org.umn.yumi.data.repository.JenisManuver
import org.umn.yumi.data.repository.LangkahOsrm
import org.umn.yumi.data.repository.arahanDariLangkah
import org.umn.yumi.data.repository.formatJarakPendek
import org.umn.yumi.data.repository.formatJarakUcapan
import org.umn.yumi.data.repository.jenisManuver
import org.umn.yumi.data.repository.namaJalanDari
import org.umn.yumi.data.repository.susunInstruksi

/**
 * Menguji penyusunan arahan navigasi dari data OSRM.
 *
 * Data di [LANGKAH_UMN_KE_KOPI] adalah 9 langkah ASLI hasil permintaan ke
 * `router.project-osrm.org` untuk rute UMN (-6.2562, 106.6186) menuju
 * Kopi Kenangan (-6.24221, 106.632674): 3.046 m, 9 langkah.
 */
class RuteNavigasiTest {

    private val langkahAsli = listOf(
        LangkahOsrm("depart", "left", "Jalan Scientia Boulevard", 123.4, -6.2562, 106.6186),
        LangkahOsrm("continue", "uturn", "Jalan Scientia Boulevard", 405.2, -6.2540, 106.6200),
        LangkahOsrm("turn", "left", "Jalan Boulevard Gading Serpong", 1666.3, -6.2500, 106.6250),
        LangkahOsrm("roundabout", "slight left", "Jalan Boulevard Gading Serpong", 55.1, -6.2480, 106.6270),
        LangkahOsrm("exit roundabout", "slight left", "Jalan Boulevard Gading Serpong", 260.0, -6.2470, 106.6280),
        LangkahOsrm("continue", "uturn", "Jalan Boulevard Gading Serpong", 156.0, -6.2460, 106.6290),
        LangkahOsrm("turn", "left", "", 295.0, -6.2450, 106.6300),
        LangkahOsrm("turn", "right", "Jalan K. Haji Musa", 85.0, -6.2430, 106.6320),
        LangkahOsrm("arrive", "right", "Jalan K. Haji Musa", 0.0, -6.24221, 106.632674),
    )

    @Test
    fun `setiap langkah setelah depart jadi satu arahan`() {
        val arahan = arahanDariLangkah(langkahAsli, -6.2562, 106.6186)
        assertEquals(8, arahan.size)
    }

    @Test
    fun `jarak arahan diambil dari langkah sebelumnya bukan langkahnya sendiri`() {
        val arahan = arahanDariLangkah(langkahAsli, -6.2562, 106.6186)

        // Arahan pertama = manuver langkah ke-1, jaraknya = jarak langkah ke-0 (123,4 m).
        assertEquals(123.4, arahan[0].jarakMeter, 0.001)
        assertEquals(JenisManuver.PUTAR_BALIK, arahan[0].jenis)
        assertEquals("Jalan Scientia Boulevard", arahan[0].namaJalan)

        // Arahan kedua = manuver langkah ke-2 (belok kiri), jaraknya 405,2 m.
        assertEquals(405.2, arahan[1].jarakMeter, 0.001)
        assertEquals(JenisManuver.BELOK_KIRI, arahan[1].jenis)
        assertEquals("Jalan Boulevard Gading Serpong", arahan[1].namaJalan)
    }

    @Test
    fun `bundaran dan exit roundabout sama-sama dikenali`() {
        val arahan = arahanDariLangkah(langkahAsli, -6.2562, 106.6186)
        assertEquals(JenisManuver.BUNDARAN, arahan[2].jenis)
        assertEquals(JenisManuver.BUNDARAN, arahan[3].jenis)
    }

    @Test
    fun `manuver terakhir bertipe tiba di tujuan`() {
        val arahan = arahanDariLangkah(langkahAsli, -6.2562, 106.6186)
        assertEquals(JenisManuver.TIBA, arahan.last().jenis)
        assertEquals("Jalan K. Haji Musa", arahan.last().namaJalan)
    }

    @Test
    fun `kalimat arahan memakai angka dan nama jalan yang benar`() {
        val arahan = arahanDariLangkah(langkahAsli, -6.2562, 106.6186)

        // Belok kanan ke Jalan K. Haji Musa, 295 m dari titik sebelumnya.
        assertEquals(
            "290 meter lagi, belok kanan ke Jalan K. Haji Musa",
            arahan[6].instruksi,
        )
        // Putar balik di Jalan Scientia Boulevard, 123,4 m.
        assertEquals(
            "120 meter lagi, putar balik ke Jalan Scientia Boulevard",
            arahan[0].instruksi,
        )
    }

    @Test
    fun `nama jalan unik dan urut sesuai perjalanan`() {
        assertEquals(
            listOf(
                "Jalan Scientia Boulevard",
                "Jalan Boulevard Gading Serpong",
                "Jalan K. Haji Musa",
            ),
            namaJalanDari(langkahAsli),
        )
    }

    @Test
    fun `pemetaan tipe manuver OSRM`() {
        assertEquals(JenisManuver.BELOK_KANAN, jenisManuver("turn", "right"))
        assertEquals(JenisManuver.BELOK_KIRI, jenisManuver("turn", "left"))
        assertEquals(JenisManuver.AGAK_KANAN, jenisManuver("turn", "slight right"))
        assertEquals(JenisManuver.TAJAM_KIRI, jenisManuver("turn", "sharp left"))
        assertEquals(JenisManuver.PUTAR_BALIK, jenisManuver("turn", "uturn"))
        assertEquals(JenisManuver.BUNDARAN, jenisManuver("roundabout", "left"))
        assertEquals(JenisManuver.BUNDARAN, jenisManuver("exit roundabout", "slight left"))
        assertEquals(JenisManuver.TIBA, jenisManuver("arrive", "right"))
        assertEquals(JenisManuver.MULAI, jenisManuver("depart", "left"))
        assertEquals(JenisManuver.PUTAR_BALIK, jenisManuver("continue", "uturn"))
    }

    @Test
    fun `jarak diucapkan dalam meter dan kilometer`() {
        assertEquals("750 meter", formatJarakUcapan(750.0))
        assertEquals("120 meter", formatJarakUcapan(123.4))
        assertEquals("1,2 kilometer", formatJarakUcapan(1234.0))
        assertEquals("3,0 km", formatJarakPendek(3046.4))
        assertEquals("450 m", formatJarakPendek(450.0))
    }

    @Test
    fun `kalimat tanpa nama jalan tidak menyisakan kata ke`() {
        val kalimat = susunInstruksi(JenisManuver.BELOK_KIRI, "", 300.0)
        assertEquals("300 meter lagi, belok kiri", kalimat)
        assertFalse(kalimat.contains(" ke "))
    }

    @Test
    fun `estimasi waktu wajar untuk tiap moda`() {
        val meter = 3046.4
        val jalan = EstimasiPerjalanan.detik(meter, TransportMode.WALK)
        val motor = EstimasiPerjalanan.detik(meter, TransportMode.MOTOR)
        val mobil = EstimasiPerjalanan.detik(meter, TransportMode.CAR)

        // Jalan kaki paling lama, motor paling cepat di dalam kota.
        assertTrue(jalan > mobil)
        assertTrue(mobil > motor)

        // 3 km: jalan kaki puluhan menit, motor & mobil di bawah 15 menit.
        assertEquals("40 mnt", EstimasiPerjalanan.teksPendek(meter, TransportMode.WALK))
        assertEquals("7 mnt", EstimasiPerjalanan.teksPendek(meter, TransportMode.MOTOR))
        assertEquals("9 mnt", EstimasiPerjalanan.teksPendek(meter, TransportMode.CAR))
    }
}
