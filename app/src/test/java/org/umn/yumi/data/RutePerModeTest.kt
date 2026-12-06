package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.repository.EstimasiPerjalanan
import org.umn.yumi.data.repository.durasiUntukMode
import org.umn.yumi.data.repository.formatJarakPendek

/**
 * Menguji pembagian kerja antar moda transportasi di halaman rute.
 *
 * Angka acuan diambil dari permintaan ASLI ke server rute OSM untuk perjalanan
 * UMN (-6.2562, 106.6186) menuju Kopi Kenangan (-6.24221, 106.632674):
 *  - profil `foot` : 2.623 m, 2.098,7 detik (34 menit), 20 langkah
 *  - profil `car`  : 3.046 m,   255,5 detik (4 menit),  9 langkah
 *
 * Perhatikan jaraknya memang BEDA (2,6 km vs 3,0 km) — rute pejalan kaki boleh
 * memotong lewat jalan kecil yang tidak bisa dilewati mobil. Itulah bukti bahwa
 * tiap moda benar-benar memakai mesin rute sendiri, bukan sekadar ganti angka.
 */
class RutePerModeTest {

    // ---- durasi per moda -------------------------------------------------

    @Test
    fun `jalan kaki memakai durasi profil foot apa adanya`() {
        assertEquals(2098.7, durasiUntukMode(2098.7, TransportMode.WALK), 0.01)
    }

    @Test
    fun `mobil memakai durasi profil car apa adanya`() {
        assertEquals(255.5, durasiUntukMode(255.5, TransportMode.CAR), 0.01)
    }

    @Test
    fun `motor dikoreksi 15 persen lebih cepat dari mobil`() {
        assertEquals(217.175, durasiUntukMode(255.5, TransportMode.MOTOR), 0.01)
    }

    @Test
    fun `motor selalu lebih cepat dari mobil untuk durasi yang sama`() {
        val mentah = 600.0
        assertTrue(durasiUntukMode(mentah, TransportMode.MOTOR) < durasiUntukMode(mentah, TransportMode.CAR))
        assertTrue(durasiUntukMode(mentah, TransportMode.MOTOR) > 0.0)
    }

    @Test
    fun `durasi kosong tetap nol`() {
        assertEquals(0.0, durasiUntukMode(0.0, TransportMode.MOTOR), 0.001)
    }

    // ---- teks waktu yang tampil di tombol mode ---------------------------

    @Test
    fun `durasi kaki 2098 detik tampil 34 menit`() {
        assertEquals("34 mnt", EstimasiPerjalanan.teksDariDetik(2098.7))
    }

    @Test
    fun `durasi mobil 255 detik tampil 4 menit`() {
        assertEquals("4 mnt", EstimasiPerjalanan.teksDariDetik(255.5))
    }

    @Test
    fun `durasi motor 217 detik tampil 3 menit`() {
        assertEquals("3 mnt", EstimasiPerjalanan.teksDariDetik(217.175))
    }

    @Test
    fun `durasi nol detik tetap tampil minimal 1 menit`() {
        assertEquals("1 mnt", EstimasiPerjalanan.teksDariDetik(1.0))
    }

    @Test
    fun `durasi lebih dari sejam tampil jam dan menit`() {
        assertEquals("1 jam 5", EstimasiPerjalanan.teksDariDetik(3900.0))
    }

    @Test
    fun `teks panjang dipakai di ringkasan ETA`() {
        assertEquals("34 menit", EstimasiPerjalanan.teksPanjangDariDetik(2098.7))
        assertEquals("1 jam 5 menit", EstimasiPerjalanan.teksPanjangDariDetik(3900.0))
    }

    // ---- jarak -----------------------------------------------------------

    @Test
    fun `jarak kaki dan mobil ditampilkan dengan satuan yang benar`() {
        assertEquals("2,6 km", formatJarakPendek(2623.0))
        assertEquals("3,0 km", formatJarakPendek(3046.0))
    }
}
