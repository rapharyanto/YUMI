package org.umn.yumi.data.navigasi

import org.osmdroid.util.GeoPoint
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.repository.Arahan
import org.umn.yumi.data.repository.JenisManuver
import org.umn.yumi.data.repository.RuteHasil
import org.umn.yumi.data.repository.susunInstruksi
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// =====================================================================
// ENGINE NAVIGASI (FASE 2)
//
// Semua perhitungan turn-by-turn ada di sini dan TIDAK menyentuh Android
// sama sekali, supaya bisa diuji lewat unit test (app/src/test/...).
//
// Ide dasarnya: rute bukan cuma daftar titik, tapi garis dengan panjang.
// Posisi user "diproyeksikan" ke garis itu sehingga kita tahu:
//   s = sudah berapa meter user menempuh rute (diukur SEPANJANG rute)
//   d = berapa meter user melenceng dari garis rute
// Dari situ semua angka navigasi dihitung — persis cara kerja aplikasi
// navigasi sungguhan:
//   jarak ke belokan = s(belokan) - s(user)      (sepanjang rute, bukan garis lurus)
// =====================================================================

/** Titik user setelah diproyeksikan ke garis rute. */
data class TitikRute(
    /** Koordinat hasil proyeksi (bisa beda tipis dari posisi GPS asli). */
    val lat: Double,
    val lng: Double,
    /** Jarak tempuh sepanjang rute dari titik awal (meter). */
    val sMeter: Double,
    /** Jarak tegak lurus dari garis rute (meter). 0 = tepat di atas rute. */
    val keluarMeter: Double,
    /** Indeks segmen polyline tempat user berada. */
    val segmen: Int,
)

/** Satu belokan, sudah dipetakan ke jarak sepanjang rute. */
data class Belokan(
    val arahan: Arahan,
    /** Posisi belokan ini di rute, diukur dari titik awal (meter). */
    val sMeter: Double,
)

/** Keadaan navigasi pada satu momen. Semua angka siap tampil/diucapkan. */
data class Kemajuan(
    val titik: TitikRute,
    /** Indeks belokan yang sedang dituju (0..belokan.lastIndex). */
    val indeksBelokan: Int,
    /** Jarak SEPANJANG RUTE menuju belokan berikutnya (meter). */
    val jarakKeBelokanMeter: Double,
    /** Sisa jarak sampai tujuan (meter). */
    val jarakSisaMeter: Double,
    /** Sisa waktu menurut mesin rute (detik). */
    val sisaDetik: Double,
    /** 0..1 — seberapa jauh perjalanan sudah ditempuh. */
    val progres: Float,
    /** Jarak melenceng dari rute (meter). */
    val keluarRuteMeter: Double,
    /** Arah jalan pada posisi user sekarang (derajat, 0 = utara). */
    val arahRute: Float,
    /** Sudah sampai di tujuan. */
    val tiba: Boolean,
    /** Indeks belokan baru saja berubah (user baru melewati sebuah belokan). */
    val gantiBelokan: Boolean,
)

/** Dari mana arah hadap user diambil — dipakai UI untuk menandai sumbernya. */
enum class SumberArah { GPS, KOMPAS, RUTE, TIDAK_ADA }

/**
 * Mesin navigasi untuk satu rute.
 *
 * Satu instance dipakai selama perjalanan; ia menyimpan posisi terakhir
 * supaya progres tidak "mundur" gara-gara GPS goyang beberapa meter.
 */
class NavigasiEngine(
    val rute: RuteHasil,
    val mode: TransportMode,
) {

    /** Titik polyline rute. */
    val titik: List<GeoPoint> = rute.titik

    /** kumulatif[i] = jarak dari titik[0] ke titik[i] (meter). */
    private val kumulatif: DoubleArray

    /** Panjang total garis rute (meter). */
    val totalMeter: Double

    /** Belokan terurut berdasarkan jarak sepanjang rute. */
    val belokan: List<Belokan>

    // --- keadaan yang bertahan antar update ---
    private var sTerakhir = 0.0
    private var segmenTerakhir = 0
    private var indeksTerakhir = 0
    private var keluarBerturut = 0

    /** true kalau user sudah beberapa kali berturut-turut keluar dari rute. */
    var perluRuteUlang: Boolean = false
        private set

    init {
        val n = titik.size
        if (n < 2) {
            kumulatif = doubleArrayOf(0.0)
            totalMeter = 0.0
        } else {
            kumulatif = DoubleArray(n)
            kumulatif[0] = 0.0
            for (i in 1 until n) {
                kumulatif[i] = kumulatif[i - 1] + Geometri.jarakMeter(
                    titik[i - 1].latitude, titik[i - 1].longitude,
                    titik[i].latitude, titik[i].longitude,
                )
            }
            totalMeter = kumulatif[n - 1]
        }

        // Petakan tiap arahan ke jarak sepanjang rute. Titik manuver dari
        // OSRM/Valhalla selalu berada di atas garis rute, jadi proyeksikan
        // saja — hasilnya lebih teliti daripada mencari titik terdekat.
        val hasil = rute.arahan.map { a ->
            val s = if (titik.size < 2) 0.0 else proyeksikan(a.titik.latitude, a.titik.longitude, -1).sMeter
            Belokan(a, s)
        }.sortedBy { it.sMeter }
        belokan = hasil.ifEmpty {
            // Rute tanpa arahan (mis. garis lurus cadangan): tetap ada satu
            // "belokan" berupa titik tujuan supaya UI tidak kosong.
            listOf(Belokan(rute.arahan.firstOrNull() ?: Arahan(
                jenis = JenisManuver.TIBA,
                namaJalan = "",
                jarakMeter = totalMeter,
                titik = titik.lastOrNull() ?: GeoPoint(0.0, 0.0),
                instruksi = "Tujuan kamu sudah dekat",
            ), totalMeter))
        }
    }

    /** Segmen yang mungkin ditempuh user, untuk pencarian proyeksi cepat. */
    private fun rentangSegmen(sekitar: Int, jendela: Int): IntRange {
        if (sekitar < 0) return 0 until (titik.size - 1).coerceAtLeast(0)
        val awal = (sekitar - jendela).coerceAtLeast(0)
        val akhir = (sekitar + jendela).coerceAtMost(titik.size - 2)
        return if (akhir < awal) 0 until (titik.size - 1).coerceAtLeast(0) else awal..akhir
    }

    /**
     * Cari titik pada rute yang paling dekat dengan posisi user.
     *
     * [sekitar] = indeks segmen terakhir (pencarian dipersempit di sekitarnya
     * supaya murah). Kalau hasilnya jauh, otomatis cari ulang di seluruh rute
     * — ini yang membuat aplikasi tetap benar kalau user tiba-tiba melompat
     * (GPS baru hidup, atau user keluar-masuk rute).
     */
    fun proyeksikan(lat: Double, lng: Double, sekitar: Int = -1): TitikRute {
        if (titik.size < 2) {
            return TitikRute(lat, lng, 0.0, Geometri.jarakMeter(lat, lng, titik.firstOrNull()?.latitude ?: lat, titik.firstOrNull()?.longitude ?: lng), 0)
        }
        var terbaik: TitikRute? = null
        for (i in rentangSegmen(sekitar, 60)) {
            val kandidat = proyeksiSegmen(lat, lng, i)
            if (terbaik == null || kandidat.keluarMeter < terbaik!!.keluarMeter) terbaik = kandidat
        }
        // Pencarian lokal bisa salah kalau user jauh dari segmen terakhir.
        if (sekitar >= 0 && (terbaik?.keluarMeter ?: 0.0) > 80.0) {
            return proyeksikan(lat, lng, -1)
        }
        return terbaik ?: TitikRute(lat, lng, 0.0, 0.0, 0)
    }

    private fun proyeksiSegmen(lat: Double, lng: Double, i: Int): TitikRute {
        val a = titik[i]
        val b = titik[i + 1]
        val p = Geometri.proyeksiKeSegmen(lat, lng, a.latitude, a.longitude, b.latitude, b.longitude)
        val panjangSegmen = kumulatif[i + 1] - kumulatif[i]
        return TitikRute(
            lat = p.lat,
            lng = p.lng,
            sMeter = kumulatif[i] + p.t * panjangSegmen,
            keluarMeter = p.jarakMeter,
            segmen = i,
        )
    }

    /**
     * Perbarui keadaan navigasi dengan posisi user terbaru.
     *
     * Progres sengaja dibuat tidak bisa mundur: GPS di dalam kota sering
     * melompat 10–20 m ke belakang, dan kalau dibiarkan angka jarak ke
     * belokan akan naik-turun terus ("400 m… 380 m… 410 m…").
     */
    fun perbarui(lat: Double, lng: Double): Kemajuan {
        val proyeksi = proyeksikan(lat, lng, if (sTerakhir > 0.0) segmenTerakhir else -1)
        val keluar = proyeksi.keluarMeter

        // Keluar rute dihitung dari dua pembacaan berturut-turut supaya satu
        // kali GPS meleset tidak langsung memicu perhitungan rute baru.
        if (keluar <= ambangKeluarRute(mode)) {
            if (proyeksi.sMeter >= sTerakhir) {
                sTerakhir = proyeksi.sMeter
                segmenTerakhir = proyeksi.segmen
            }
            keluarBerturut = 0
            perluRuteUlang = false
        } else {
            keluarBerturut++
            perluRuteUlang = keluarBerturut >= 3
        }

        val s = sTerakhir
        val indeks = indeksBelokanUntuk(s)
        val ganti = indeks != indeksTerakhir
        indeksTerakhir = indeks

        val sBelokan = belokan.getOrNull(indeks)?.sMeter ?: totalMeter
        val sisa = (totalMeter - s).coerceAtLeast(0.0)
        val jarakTujuan = Geometri.jarakMeter(
            lat, lng,
            titik.lastOrNull()?.latitude ?: lat,
            titik.lastOrNull()?.longitude ?: lng,
        )

        return Kemajuan(
            titik = TitikRute(
                lat = proyeksi.lat,
                lng = proyeksi.lng,
                sMeter = s,
                keluarMeter = keluar,
                segmen = proyeksi.segmen,
            ),
            indeksBelokan = indeks,
            jarakKeBelokanMeter = (sBelokan - s).coerceAtLeast(0.0),
            jarakSisaMeter = sisa,
            sisaDetik = if (totalMeter > 0.0) rute.durasiDetik * (sisa / totalMeter) else 0.0,
            progres = if (totalMeter > 0.0) (s / totalMeter).toFloat().coerceIn(0f, 1f) else 0f,
            keluarRuteMeter = keluar,
            arahRute = arahRutePada(s),
            tiba = sisa < AMBANG_TIBA_METER && jarakTujuan < AMBANG_TIBA_METER + 10.0,
            gantiBelokan = ganti,
        )
    }

    /**
     * Belokan berikutnya = belokan pertama yang posisinya masih di depan user.
     * Toleransi 2 m dipakai supaya belokan yang baru saja dilewati langsung
     * dianggap selesai (kalau tidak, user "nyangkut" di belokan yang sama).
     */
    private fun indeksBelokanUntuk(s: Double): Int {
        val i = belokan.indexOfFirst { it.sMeter > s + 2.0 }
        return if (i < 0) belokan.lastIndex.coerceAtLeast(0) else i
    }

    /** Arah garis rute di posisi [s] (lihat ~20 m ke depan). */
    fun arahRutePada(s: Double): Float {
        if (titik.size < 2) return 0f
        val depan = titikPada(s + 20.0)
        val kini = titikPada(s)
        if (Geometri.jarakMeter(kini.latitude, kini.longitude, depan.latitude, depan.longitude) < 1.0) {
            return Geometri.bearing(kini.latitude, kini.longitude, titik.last().latitude, titik.last().longitude)
        }
        return Geometri.bearing(kini.latitude, kini.longitude, depan.latitude, depan.longitude)
    }

    /** Koordinat pada jarak [s] sepanjang rute. */
    fun titikPada(s: Double): GeoPoint {
        if (titik.isEmpty()) return GeoPoint(0.0, 0.0)
        if (titik.size == 1 || s <= 0.0) return titik.first()
        if (s >= totalMeter) return titik.last()
        var i = 0
        while (i < kumulatif.size - 2 && kumulatif[i + 1] < s) i++
        val panjang = kumulatif[i + 1] - kumulatif[i]
        val t = if (panjang <= 0.0) 0.0 else (s - kumulatif[i]) / panjang
        val a = titik[i]
        val b = titik[i + 1]
        return GeoPoint(
            a.latitude + (b.latitude - a.latitude) * t,
            a.longitude + (b.longitude - a.longitude) * t,
        )
    }

    /** Potongan rute yang SUDAH ditempuh (untuk digambar abu-abu). */
    fun bagianDilalui(): List<GeoPoint> {
        if (titik.size < 2 || sTerakhir <= 0.0) return emptyList()
        val hasil = mutableListOf<GeoPoint>()
        for (i in 0..segmenTerakhir.coerceAtMost(titik.size - 2)) hasil.add(titik[i])
        hasil.add(titikPada(sTerakhir))
        return hasil
    }

    /** Potongan rute yang MASIH harus ditempuh (untuk digambar coral). */
    fun bagianTersisa(): List<GeoPoint> {
        if (titik.size < 2) return titik
        val hasil = mutableListOf<GeoPoint>()
        hasil.add(titikPada(sTerakhir))
        for (i in (segmenTerakhir + 1) until titik.size) hasil.add(titik[i])
        return hasil
    }

    /** Belokan yang sedang dituju. */
    fun belokanSekarang(k: Kemajuan): Belokan? = belokan.getOrNull(k.indeksBelokan)

    /** Belokan sesudahnya — ditampilkan sebagai "lalu …" seperti GMaps. */
    fun belokanBerikut(k: Kemajuan): Belokan? = belokan.getOrNull(k.indeksBelokan + 1)

    companion object {
        /** Di bawah jarak ini user dianggap sudah sampai. */
        const val AMBANG_TIBA_METER = 25.0

        /**
         * Seberapa jauh user boleh melenceng sebelum dianggap keluar rute.
         * Pejalan kaki lebih ketat karena trotoar/jalan kaki bisa sangat
         * dekat dengan garis rute; kendaraan diberi ruang lebih karena
         * GPS di dalam mobil sering meleset.
         */
        fun ambangKeluarRute(mode: TransportMode): Double = when (mode) {
            TransportMode.WALK -> 30.0
            TransportMode.MOTOR -> 45.0
            TransportMode.CAR -> 50.0
        }
    }
}

// =====================================================================
// PENGUMUMAN SUARA
// =====================================================================

/**
 * Menentukan kapan instruksi diucapkan.
 *
 * Aplikasi navigasi sungguhan mengucapkan instruksi di ambang jarak tertentu
 * ("500 meter lagi…", "200 meter lagi…", "belok kanan sekarang"), bukan tiap
 * kali posisi berubah. Kelas ini menyimpan ambang mana yang sudah diucapkan
 * untuk tiap belokan supaya tidak ada kalimat yang dobel.
 */
class Pengumuman(private val mode: TransportMode) {

    private val sudah = mutableSetOf<String>()

    fun reset() = sudah.clear()

    /**
     * Ucapan pembuka saat navigasi dimulai (atau setelah rute baru).
     *
     * Selalu bicara — user baru saja menekan tombol dan berhak tahu harus ke
     * mana. Semua ambang jarak yang lebih jauh dari posisi sekarang ikut
     * ditandai sudah diucapkan, supaya tidak langsung dobel satu detik
     * kemudian ("500 meter lagi…" lalu "480 meter lagi…").
     */
    fun pembuka(k: Kemajuan, daftar: List<Belokan>): String {
        val b = daftar.getOrNull(k.indeksBelokan) ?: return "Mulai navigasi"
        val jarak = k.jarakKeBelokanMeter
        ambangJarak(mode).filter { it >= jarak }.forEach { sudah.add("${k.indeksBelokan}:$it") }
        if (b.arahan.jenis == JenisManuver.TIBA) {
            return "Tujuan kamu ${formatJarakUcapanRingkas(jarak)} lagi"
        }
        return susunInstruksi(b.arahan.jenis, b.arahan.namaJalan, bulatkanUcapan(jarak))
    }

    /**
     * @return kalimat yang harus diucapkan sekarang, atau null kalau belum
     *         waktunya / sudah pernah diucapkan.
     */
    fun untuk(k: Kemajuan, daftar: List<Belokan>): String? {
        val b = daftar.getOrNull(k.indeksBelokan) ?: return null
        val jarak = k.jarakKeBelokanMeter
        val idx = k.indeksBelokan

        // 1) "Sekarang" — hanya untuk belokan sungguhan, bukan titik akhir.
        if (jarak <= AMBANG_SEKARANG && b.arahan.jenis != JenisManuver.TIBA) {
            val kunci = "sekarang:$idx"
            if (sudah.add(kunci)) {
                return instruksiSekarang(b.arahan.jenis, b.arahan.namaJalan)
            }
        }

        // 2) Ambang jarak: ambil ambang terdekat yang belum diucapkan, lalu
        //    tandai semua ambang yang lebih jauh sebagai sudah (karena user
        //    sudah melewatinya).
        val tercapai = ambangJarak(mode).filter { jarak <= it }.sorted()
        val baru = tercapai.firstOrNull { "$idx:$it" !in sudah } ?: return null
        tercapai.filter { it >= baru }.forEach { sudah.add("$idx:$it") }

        if (b.arahan.jenis == JenisManuver.TIBA) {
            return "Tujuan kamu ${formatJarakUcapanRingkas(jarak)} lagi"
        }
        // Ucapkan jarak yang sebenarnya (dibulatkan), bukan angka ambang,
        // supaya kalimatnya jujur: "320 meter lagi, belok kanan ke …".
        return susunInstruksi(b.arahan.jenis, b.arahan.namaJalan, bulatkanUcapan(jarak))
    }

    private fun ambangJarak(mode: TransportMode): List<Double> = when (mode) {
        TransportMode.WALK -> listOf(15.0, 40.0, 100.0, 200.0)
        TransportMode.MOTOR -> listOf(25.0, 80.0, 200.0, 500.0)
        TransportMode.CAR -> listOf(30.0, 100.0, 250.0, 600.0)
    }

    private val AMBANG_SEKARANG: Double
        get() = when (mode) {
            TransportMode.WALK -> 12.0
            TransportMode.MOTOR -> 20.0
            TransportMode.CAR -> 25.0
        }

    /** Bulatkan jarak supaya enak diucapkan ("320 meter", bukan "317 meter"). */
    private fun bulatkanUcapan(meter: Double): Double = when {
        meter >= 1000 -> (meter / 100).toInt() * 100.0
        meter >= 100 -> (meter / 50).toInt() * 50.0
        else -> (meter / 10).toInt() * 10.0
    }
}

/** "Belok kanan sekarang ke Jalan X" — instruksi saat belokan tepat di depan. */
internal fun instruksiSekarang(jenis: JenisManuver, namaJalan: String): String {
    val ke = if (namaJalan.isNotBlank()) " ke $namaJalan" else ""
    return when (jenis) {
        JenisManuver.BELOK_KANAN -> "Belok kanan sekarang$ke"
        JenisManuver.BELOK_KIRI -> "Belok kiri sekarang$ke"
        JenisManuver.AGAK_KANAN -> "Ambil jalur agak ke kanan$ke"
        JenisManuver.AGAK_KIRI -> "Ambil jalur agak ke kiri$ke"
        JenisManuver.TAJAM_KANAN -> "Tajam ke kanan sekarang$ke"
        JenisManuver.TAJAM_KIRI -> "Tajam ke kiri sekarang$ke"
        JenisManuver.PUTAR_BALIK -> "Putar balik sekarang$ke"
        JenisManuver.BUNDARAN -> "Masuk bundaran sekarang$ke"
        JenisManuver.LURUS, JenisManuver.MULAI -> "Lurus terus$ke"
        JenisManuver.TIBA -> "Tujuan kamu sudah dekat"
        else -> "Lanjutkan perjalanan$ke"
    }
}

/** "320 meter" / "1,4 kilometer" — versi ringkas untuk kalimat tujuan. */
internal fun formatJarakUcapanRingkas(meter: Double): String = when {
    meter < 1000 -> "${(meter / 10).toInt() * 10} meter"
    else -> String.format(Locale.US, "%.1f", meter / 1000).replace('.', ',') + " kilometer"
}

// =====================================================================
// ARAH HADAP (fusion GPS + kompas)
// =====================================================================

/**
 * Menentukan arah hadap user.
 *
 * Aturannya sama seperti aplikasi navigasi sungguhan:
 * - Kalau user BERGERAK cukup cepat, pakai arah gerak dari GPS. Ini paling
 *   jujur: menunjukkan ke mana user benar-benar pergi, bukan ke mana HP
 *   diarahkan.
 * - Kalau user diam/lambat (mis. berhenti di lampu merah, atau jalan pelan),
 *   GPS tidak punya arah yang bisa dipercaya. Di sinilah kompas dipakai —
 *   persis seperti Google Maps yang panahnya ikut arah HP saat berhenti.
 * - Kalau kompas tidak ada / tidak akurat, pakai arah garis rute.
 *
 * Semua perpindahan arah dihaluskan lewat interpolasi sudut terpendek,
 * supaya panah tidak pernah "berputar jauh" gara-gara 359° → 1°.
 */
object ArahHadap {

    /** Di bawah kecepatan ini GPS dianggap tidak punya arah yang valid. */
    const val KECEPATAN_MIN_GPS = 1.2 // m/s ≈ 4,3 km/jam

    fun normalisasi(derajat: Float): Float {
        var d = derajat % 360f
        if (d < 0f) d += 360f
        return d
    }

    /** Selisih sudut terpendek dari [dari] ke [ke], di rentang -180..180. */
    fun selisih(dari: Float, ke: Float): Float {
        var d = (ke - dari) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }

    /** Interpolasi sudut: geser [lama] menuju [baru] sebesar [faktor] (0..1). */
    fun haluskan(lama: Float, baru: Float, faktor: Float): Float =
        normalisasi(lama + selisih(lama, baru) * faktor.coerceIn(0f, 1f))

    /**
     * Gabungkan semua sumber arah menjadi satu angka.
     *
     * @param arahGps bearing dari GPS (null kalau perangkat tidak memberi)
     * @param arahKompas azimuth kompas (null kalau sensor tidak ada)
     * @param kecepatan kecepatan user (m/s)
     * @param arahRute arah garis rute — cadangan terakhir
     * @param sebelumnya arah hasil perhitungan sebelumnya (untuk haluskan)
     */
    fun gabung(
        arahGps: Float?,
        arahKompas: Float?,
        kecepatan: Double,
        arahRute: Float,
        sebelumnya: Float?,
    ): Pair<Float, SumberArah> {
        val target: Float
        val sumber: SumberArah
        val faktor: Float

        if (arahGps != null && kecepatan >= KECEPATAN_MIN_GPS) {
            target = arahGps
            sumber = SumberArah.GPS
            // GPS sudah cukup halus; faktor besar supaya panah responsif.
            faktor = 0.35f
        } else if (arahKompas != null) {
            target = arahKompas
            sumber = SumberArah.KOMPAS
            // Kompas lebih goyang, jadi digeser lebih pelan.
            faktor = 0.18f
        } else {
            target = arahRute
            sumber = SumberArah.RUTE
            faktor = 0.25f
        }

        val hasil = if (sebelumnya == null) normalisasi(target)
        else haluskan(sebelumnya, target, faktor)
        return hasil to sumber
    }
}

// =====================================================================
// GEOMETRI DASAR
// =====================================================================

/** Hasil proyeksi satu titik ke satu segmen garis. */
data class ProyeksiSegmen(
    val t: Double,
    val jarakMeter: Double,
    val lat: Double,
    val lng: Double,
)

object Geometri {

    private const val METER_PER_DERAJAT_LAT = 111_132.0

    fun meterPerDerajatLng(lat: Double): Double =
        111_320.0 * cos(Math.toRadians(lat))

    /** Jarak dua koordinat (meter) — Haversine. */
    fun jarakMeter(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /** Arah dari titik 1 ke titik 2 (derajat, 0 = utara, 90 = timur). */
    fun bearing(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dLng = Math.toRadians(lng2 - lng1)
        val y = sin(dLng) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dLng)
        return ArahHadap.normalisasi(Math.toDegrees(atan2(y, x)).toFloat())
    }

    /**
     * Proyeksikan titik P ke segmen A–B.
     *
     * Dihitung di bidang datar lokal (meter) karena segmen rute hanya
     * beberapa puluh meter — pada skala itu bumi boleh dianggap datar, dan
     * hasilnya jauh lebih sederhana daripada memakai proyeksi bola.
     */
    fun proyeksiKeSegmen(
        pLat: Double, pLng: Double,
        aLat: Double, aLng: Double,
        bLat: Double, bLng: Double,
    ): ProyeksiSegmen {
        val mLat = METER_PER_DERAJAT_LAT
        val mLng = meterPerDerajatLng(pLat)

        // P sebagai titik asal (0,0).
        val ax = (aLng - pLng) * mLng
        val ay = (aLat - pLat) * mLat
        val bx = (bLng - pLng) * mLng
        val by = (bLat - pLat) * mLat

        val dx = bx - ax
        val dy = by - ay
        val panjang2 = dx * dx + dy * dy
        val t = if (panjang2 <= 0.0) 0.0 else ((-ax * dx) + (-ay * dy)) / panjang2
        val tc = t.coerceIn(0.0, 1.0)
        val qx = ax + tc * dx
        val qy = ay + tc * dy
        val jarak = sqrt(qx * qx + qy * qy)

        return ProyeksiSegmen(
            t = tc,
            jarakMeter = jarak,
            lat = pLat + qy / mLat,
            lng = pLng + qx / mLng,
        )
    }
}

// =====================================================================
// FORMAT ANGKA UNTUK UI NAVIGASI
// =====================================================================

/** "25 m" / "350 m" / "1,2 km" — angka besar di kartu instruksi. */
fun formatJarakNavigasi(meter: Double): String = when {
    meter < 10.0 -> "Sekarang"
    meter < 1000.0 -> {
        // Dibulatkan ke 10 m terdekat: "347 m" lebih enak dibaca "350 m".
        val bulat = (meter / 10.0).roundToInt() * 10
        "$bulat m"
    }
    else -> String.format(Locale.US, "%.1f", meter / 1000).replace('.', ',') + " km"
}

/** "4 mnt" / "1 jam 5 mnt" — sisa waktu tempuh. */
fun formatDurasiNavigasi(detik: Double): String {
    val menit = (detik / 60.0).toInt().coerceAtLeast(1)
    return if (menit < 60) "$menit mnt" else "${menit / 60} jam ${menit % 60} mnt"
}

/** "14:35" — jam perkiraan tiba. */
fun formatJamTiba(detikSisa: Double): String {
    val jam = java.text.SimpleDateFormat("HH:mm", Locale("id", "ID"))
    return jam.format(java.util.Date(System.currentTimeMillis() + (detikSisa * 1000).toLong()))
}

/** "12 km/jam" — kecepatan user saat ini. */
fun formatKecepatan(meterPerDetik: Double): String =
    "${(meterPerDetik * 3.6).toInt()} km/jam"
