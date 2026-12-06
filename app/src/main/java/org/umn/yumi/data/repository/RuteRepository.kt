package org.umn.yumi.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import org.umn.yumi.data.model.TransportMode
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Jenis manuver yang bisa diucapkan ke user. */
enum class JenisManuver {
    MULAI,
    LURUS,
    BELOK_KANAN,
    BELOK_KIRI,
    AGAK_KANAN,
    AGAK_KIRI,
    TAJAM_KANAN,
    TAJAM_KIRI,
    PUTAR_BALIK,
    BUNDARAN,
    GABUNG,
    AMBIL_JALAN,
    TIBA,
    LAINNYA,
}

/**
 * Satu arahan belokan.
 *
 * [jarakMeter] adalah jarak dari posisi user (atau dari belokan sebelumnya)
 * MENUJU belokan ini — persis angka yang diucapkan navigasi GPS
 * ("750 meter lagi, belok kanan ke Jalan Suryo").
 */
data class Arahan(
    val jenis: JenisManuver,
    val namaJalan: String,
    val jarakMeter: Double,
    val titik: GeoPoint,
    val instruksi: String,
)

/** Hasil pencarian rute: geometri garis + daftar arahan belokan. */
data class RuteHasil(
    val titik: List<GeoPoint>,
    val jarakMeter: Double,
    val arahan: List<Arahan>,
    val namaJalan: List<String>,
    /** true = datang dari server rute; false = garis lurus cadangan. */
    val dariServer: Boolean,
    /**
     * Waktu tempuh menurut mesin rute untuk moda yang diminta (detik).
     * Untuk motor nilainya sudah dikalikan faktor kecepatan motor.
     */
    val durasiDetik: Double = 0.0,
) {
    val adaBelokan: Boolean
        get() = arahan.any {
            it.jenis != JenisManuver.MULAI && it.jenis != JenisManuver.LURUS &&
                it.jenis != JenisManuver.TIBA
        }
}

/**
 * Rute jalan dari OSRM (server publik OSM, gratis, tanpa API key).
 *
 * Beberapa server dicoba berurutan karena server demo komunitas kadang
 * membatasi permintaan. Kalau semuanya gagal, dipakai garis lurus
 * (Haversine) supaya peta tetap menampilkan arah dan jarak yang benar —
 * hanya detail belokannya yang hilang.
 */
class RuteRepository {

    /**
     * Cari rute sesuai moda transportasi.
     *
     * Tiap moda memakai profil mesin rute yang berbeda, jadi jarak, waktu,
     * bahkan BENTUK garisnya bisa beda — rute jalan kaki boleh motong lewat
     * trotoar/jalan kecil yang tidak bisa dilewati mobil.
     *
     * - Jalan kaki -> OSRM profil `foot` (rute pejalan kaki sungguhan)
     * - Mobil      -> OSRM profil `car`
     * - Motor      -> Valhalla profil `motor_scooter` (mesin rute yang memang
     *                 punya profil motor: paham `motorcycle=yes/no`, dilarang
     *                 masuk jalan tol, boleh lewat jalan sempit). Kalau server
     *                 Valhalla tidak bisa dihubungi, baru jatuh ke OSRM mobil.
     *
     * Karena motor & mobil memakai MESIN yang berbeda, hasilnya memang beda —
     * bukan cuma beda angka, tapi beda jalan yang dilewati.
     */
    suspend fun cariRute(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
        mode: TransportMode = TransportMode.CAR,
    ): RuteHasil = withContext(Dispatchers.IO) {
        if (mode == TransportMode.MOTOR) {
            try {
                return@withContext valhalla(fromLat, fromLng, toLat, toLng)
            } catch (e: Exception) {
                // Server Valhalla mati / lambat: pakai OSRM mobil sebagai
                // cadangan supaya layar tidak kosong.
            }
        }
        for (server in serverUntuk(mode)) {
            try {
                return@withContext osrm(server, fromLat, fromLng, toLat, toLng, mode)
            } catch (e: Exception) {
                // Server ini gagal (timeout / diblokir / kuota). Coba berikutnya.
            }
        }
        garisLurus(fromLat, fromLng, toLat, toLng, mode)
    }

    private fun osrm(
        base: String,
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
        mode: TransportMode,
    ): RuteHasil {
        // OSRM memakai urutan lng,lat.
        val url = URL(
            "$base/route/v1/driving/$fromLng,$fromLat;$toLng,$toLat" +
                "?overview=full&geometries=geojson&steps=true"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "YUMI-UAS/1.0 (student project)")
        }
        try {
            val kode = conn.responseCode
            if (kode !in 200..299) error("OSRM HTTP $kode")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            if (json.optString("code") != "Ok") error("OSRM ${json.optString("code")}")

            return bacaRute(json, toLat, toLng, mode)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Rute motor lewat Valhalla dengan costing `motor_scooter`.
     *
     * Ini mesin rute yang benar-benar punya profil motor: paham tag
     * `motorcycle=yes/no`, menolak jalan yang dilarang motor, dan tidak
     * memasukkan jalan tol — jadi hasilnya beda jalur dari mobil, bukan cuma
     * beda angka.
     */
    private fun valhalla(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
    ): RuteHasil {
        val badan = JSONObject()
            .put(
                "locations",
                JSONArray()
                    .put(JSONObject().put("lat", fromLat).put("lon", fromLng))
                    .put(JSONObject().put("lat", toLat).put("lon", toLng)),
            )
            .put("costing", "motor_scooter")
            .put("units", "kilometers")
            .toString()

        val conn = (URL("https://valhalla1.openstreetmap.de/route").openConnection()
            as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "YUMI-UAS/1.0 (student project)")
        }
        try {
            conn.outputStream.use { it.write(badan.toByteArray()) }
            val kode = conn.responseCode
            if (kode !in 200..299) error("Valhalla HTTP $kode")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            return bacaRuteValhalla(json)
        } finally {
            conn.disconnect()
        }
    }

    /** Cadangan: garis lurus + jarak Haversine, tanpa detail belokan. */
    private fun garisLurus(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
        mode: TransportMode,
    ): RuteHasil {
        val meter = org.umn.yumi.data.model.haversineKm(fromLat, fromLng, toLat, toLng) * 1000
        return RuteHasil(
            titik = listOf(GeoPoint(fromLat, fromLng), GeoPoint(toLat, toLng)),
            jarakMeter = meter,
            arahan = listOf(
                Arahan(
                    jenis = JenisManuver.LURUS,
                    namaJalan = "",
                    jarakMeter = meter,
                    titik = GeoPoint(toLat, toLng),
                    instruksi = susunInstruksi(JenisManuver.LURUS, "", meter),
                ),
                Arahan(
                    jenis = JenisManuver.TIBA,
                    namaJalan = "",
                    jarakMeter = 0.0,
                    titik = GeoPoint(toLat, toLng),
                    instruksi = "Tujuan kamu sudah dekat",
                ),
            ),
            namaJalan = emptyList(),
            dariServer = false,
            durasiDetik = EstimasiPerjalanan.detik(meter, mode),
        )
    }

    private companion object {
        /** Profil mobil — paling lengkap & paling cepat merespons. */
        val SERVER_MOBIL = listOf(
            "https://router.project-osrm.org",
            "https://routing.openstreetmap.de/routed-car",
        )

        /**
         * Profil pejalan kaki. Server FOSSGIS `routed-foot` satu-satunya yang
         * menyediakan rute khusus kaki; server mobil tetap dipasang sebagai
         * cadangan supaya peta tidak jatuh ke garis lurus.
         */
        val SERVER_KAKI = listOf(
            "https://routing.openstreetmap.de/routed-foot",
            "https://router.project-osrm.org",
        )

        fun serverUntuk(mode: TransportMode): List<String> = when (mode) {
            TransportMode.WALK -> SERVER_KAKI
            TransportMode.MOTOR, TransportMode.CAR -> SERVER_MOBIL
        }
    }
}

/**
 * Baca jawaban Valhalla menjadi [RuteHasil].
 *
 * Dua hal yang beda dari OSRM:
 * 1. Bentuk jalannya dikirim sebagai **polyline6** (teks terkompresi), bukan
 *    daftar koordinat.
 * 2. `length` tiap manuver = jarak DARI manuver itu KE manuver berikutnya.
 *    Jadi jarak menuju sebuah belokan diambil dari manuver sebelumnya —
 *    perlakuan yang sama dengan jalur OSRM, supaya kalimat navigasi
 *    ("750 meter lagi, belok kanan...") tetap benar.
 */
internal fun bacaRuteValhalla(json: JSONObject): RuteHasil {
    val trip = json.getJSONObject("trip")
    val leg = trip.getJSONArray("legs").getJSONObject(0)
    val ringkas = trip.getJSONObject("summary")
    val titik = dekodePolyline6(leg.getString("shape"))
    val manuver = leg.getJSONArray("maneuvers")

    val arahan = mutableListOf<Arahan>()
    val namaJalan = mutableListOf<String>()
    // Mulai dari 1: manuver ke-0 cuma "mulai jalan", sama seperti step 0 OSRM.
    for (i in 1 until manuver.length()) {
        val m = manuver.getJSONObject(i)
        val jenis = jenisDariTipeValhalla(m.optInt("type", 0))
        val nama = m.optJSONArray("street_names")?.optString(0, "").orEmpty()
            .ifBlank { m.optString("name", "") }
        val jarak = manuver.getJSONObject(i - 1).optDouble("length", 0.0) * 1000.0
        val idx = m.optInt("begin_shape_index", 0)
            .coerceIn(0, (titik.size - 1).coerceAtLeast(0))
        arahan.add(
            Arahan(
                jenis = jenis,
                namaJalan = nama,
                jarakMeter = jarak,
                titik = titik.getOrElse(idx) { titik.lastOrNull() ?: GeoPoint(0.0, 0.0) },
                instruksi = susunInstruksi(jenis, nama, jarak),
            )
        )
        if (nama.isNotBlank() && namaJalan.lastOrNull() != nama) namaJalan.add(nama)
    }

    return RuteHasil(
        titik = titik,
        jarakMeter = ringkas.getDouble("length") * 1000.0,
        arahan = arahan,
        namaJalan = namaJalan,
        dariServer = true,
        durasiDetik = ringkas.getDouble("time"),
    )
}

/**
 * Pemetaan tipe manuver Valhalla -> [JenisManuver].
 *
 * Angka diambil dari `proto/descriptors/directions.proto` milik Valhalla
 * (enum Type), bukan tebakan: 3 = mulai belok kiri, 10 = belok kanan,
 * 12 = putar balik kanan, 15 = belok kiri, 26/27 = masuk/keluar bundaran.
 */
internal fun jenisDariTipeValhalla(tipe: Int): JenisManuver = when (tipe) {
    1, 2, 3 -> JenisManuver.MULAI
    4, 5, 6 -> JenisManuver.TIBA
    0, 7, 8, 22 -> JenisManuver.LURUS
    9, 23 -> JenisManuver.AGAK_KANAN
    10 -> JenisManuver.BELOK_KANAN
    11 -> JenisManuver.TAJAM_KANAN
    12, 13 -> JenisManuver.PUTAR_BALIK
    14 -> JenisManuver.TAJAM_KIRI
    15 -> JenisManuver.BELOK_KIRI
    16, 24 -> JenisManuver.AGAK_KIRI
    17, 18, 19, 20, 21 -> JenisManuver.AMBIL_JALAN
    25, 37, 38 -> JenisManuver.GABUNG
    26, 27 -> JenisManuver.BUNDARAN
    else -> JenisManuver.LAINNYA
}

/**
 * Bongkar teks polyline6 (format Valhalla & Google) jadi daftar titik.
 * Presisi 1e-6 derajat, jadi cukup teliti untuk peta jalan.
 */
internal fun dekodePolyline6(teks: String): List<GeoPoint> {
    val hasil = mutableListOf<GeoPoint>()
    var i = 0
    var lat = 0
    var lng = 0
    while (i < teks.length) {
        for (sumbu in 0..1) {
            var nilai = 0
            var geser = 0
            while (true) {
                val b = teks[i++].code - 63
                nilai = nilai or ((b and 0x1f) shl geser)
                geser += 5
                if (b < 0x20) break
            }
            val delta = if (nilai and 1 != 0) (nilai shr 1).inv() else nilai shr 1
            if (sumbu == 0) lat += delta else lng += delta
        }
        hasil.add(GeoPoint(lat / 1e6, lng / 1e6))
    }
    return hasil
}

/**
 * Arah mata angin (derajat, 0 = utara, 90 = timur) dari titik 1 ke titik 2.
 *
 * Dipakai untuk memutar peta FASE 2 supaya arah yang sedang ditempuh selalu
 * menghadap ke atas — persis seperti mode navigasi Google Maps.
 */
internal fun hitungBearing(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val dLng = Math.toRadians(lng2 - lng1)
    val y = kotlin.math.sin(dLng) * kotlin.math.cos(p2)
    val x = kotlin.math.cos(p1) * kotlin.math.sin(p2) -
        kotlin.math.sin(p1) * kotlin.math.cos(p2) * kotlin.math.cos(dLng)
    val derajat = Math.toDegrees(kotlin.math.atan2(y, x))
    return ((derajat + 360.0) % 360.0).toFloat()
}

/**
 * Koreksi waktu tempuh untuk jalur OSRM.
 *
 * Motor idealnya lewat Valhalla `motor_scooter` yang punya profil sendiri.
 * Fungsi ini hanya dipakai kalau Valhalla tidak bisa dihubungi dan rute motor
 * terpaksa memakai geometri mobil: waktunya dikoreksi 15% lebih cepat karena
 * motor lebih lincah di kemacetan.
 */
internal fun durasiUntukMode(durasiMentahDetik: Double, mode: TransportMode): Double =
    durasiMentahDetik * if (mode == TransportMode.MOTOR) 0.85 else 1.0

/**
 * Satu langkah mentah dari OSRM, sudah dilepas dari JSON supaya logika
 * penyusunan arahan bisa diuji tanpa jaringan maupun parser JSON.
 */
internal data class LangkahOsrm(
    val tipe: String,
    val modifier: String,
    val nama: String,
    val jarakMeter: Double,
    val lat: Double?,
    val lng: Double?,
)

/**
 * Susun daftar [Arahan] dari langkah-langkah OSRM.
 *
 * Aturan penting: `jarakMeter` pada langkah ke-i adalah jarak MENUJU manuver
 * ke-(i+1). Karena itu tiap arahan memakai jarak langkah sebelumnya dengan
 * jenis manuver langkah sesudahnya — inilah yang membuat kalimat
 * "750 meter lagi, belok kanan ke Jalan X" angkanya benar.
 */
internal fun arahanDariLangkah(
    langkah: List<LangkahOsrm>,
    fallbackLat: Double,
    fallbackLng: Double,
): List<Arahan> {
    val arahan = mutableListOf<Arahan>()
    for (i in 1 until langkah.size) {
        val ini = langkah[i]
        val sebelumnya = langkah[i - 1]
        val jenis = jenisManuver(ini.tipe, ini.modifier)
        val jarak = sebelumnya.jarakMeter
        val titik = if (ini.lat != null && ini.lng != null) {
            GeoPoint(ini.lat, ini.lng)
        } else {
            GeoPoint(fallbackLat, fallbackLng)
        }
        arahan.add(
            Arahan(
                jenis = jenis,
                namaJalan = ini.nama,
                jarakMeter = jarak,
                titik = titik,
                instruksi = susunInstruksi(jenis, ini.nama, jarak),
            )
        )
    }
    return arahan
}

/** Nama jalan unik sesuai urutan perjalanan (untuk ringkasan rute). */
internal fun namaJalanDari(langkah: List<LangkahOsrm>): List<String> =
    langkah.map { it.nama }.filter { it.isNotBlank() }.distinct()

/**
 * Ubah JSON balasan OSRM menjadi [RuteHasil].
 *
 * Dipisah dari [RuteRepository] supaya bisa diuji tanpa jaringan.
 * `fallbackLat/fallbackLng` dipakai kalau ada manuver tanpa koordinat.
 */
internal fun bacaRute(
    json: JSONObject,
    fallbackLat: Double,
    fallbackLng: Double,
    mode: TransportMode = TransportMode.CAR,
): RuteHasil {
    val rute = json.getJSONArray("routes").getJSONObject(0)

    val koordinat = rute.getJSONObject("geometry").getJSONArray("coordinates")
    val titik = List(koordinat.length()) { i ->
        val c = koordinat.getJSONArray(i)
        GeoPoint(c.getDouble(1), c.getDouble(0))
    }

    val langkahJson = rute.getJSONArray("legs").getJSONObject(0).getJSONArray("steps")
    val langkah = List(langkahJson.length()) { i ->
        val s = langkahJson.getJSONObject(i)
        val manuver = s.getJSONObject("maneuver")
        val lokasi = manuver.optJSONArray("location")
        LangkahOsrm(
            tipe = manuver.optString("type"),
            modifier = manuver.optString("modifier"),
            nama = s.optString("name").trim(),
            jarakMeter = s.optDouble("distance", 0.0),
            lat = lokasi?.getDouble(1),
            lng = lokasi?.getDouble(0),
        )
    }

    return RuteHasil(
        titik = titik,
        jarakMeter = rute.getDouble("distance"),
        arahan = arahanDariLangkah(langkah, fallbackLat, fallbackLng),
        namaJalan = namaJalanDari(langkah),
        dariServer = true,
        durasiDetik = durasiUntukMode(rute.optDouble("duration", 0.0), mode),
    )
}

/** Terjemahkan tipe + modifier OSRM menjadi [JenisManuver]. */
internal fun jenisManuver(tipe: String, modifier: String): JenisManuver = when (tipe) {
    "depart" -> JenisManuver.MULAI
    "arrive" -> JenisManuver.TIBA
    "roundabout", "rotary", "roundabout turn", "exit roundabout" -> JenisManuver.BUNDARAN
    "merge" -> JenisManuver.GABUNG
    "on ramp", "off ramp", "fork", "end of road", "new name", "continue", "use lane" ->
        when (modifier) {
            "slight right" -> JenisManuver.AGAK_KANAN
            "slight left" -> JenisManuver.AGAK_KIRI
            "sharp right" -> JenisManuver.TAJAM_KANAN
            "sharp left" -> JenisManuver.TAJAM_KIRI
            "right" -> JenisManuver.BELOK_KANAN
            "left" -> JenisManuver.BELOK_KIRI
            "uturn" -> JenisManuver.PUTAR_BALIK
            else -> JenisManuver.AMBIL_JALAN
        }
    "turn" -> when (modifier) {
        "right" -> JenisManuver.BELOK_KANAN
        "left" -> JenisManuver.BELOK_KIRI
        "slight right" -> JenisManuver.AGAK_KANAN
        "slight left" -> JenisManuver.AGAK_KIRI
        "sharp right" -> JenisManuver.TAJAM_KANAN
        "sharp left" -> JenisManuver.TAJAM_KIRI
        "uturn" -> JenisManuver.PUTAR_BALIK
        "straight" -> JenisManuver.LURUS
        else -> JenisManuver.LAINNYA
    }
    else -> JenisManuver.LAINNYA
}

/**
 * Susun kalimat navigasi, contoh:
 * "750 meter lagi, belok kanan ke Jalan Suryo".
 */
internal fun susunInstruksi(
    jenis: JenisManuver,
    namaJalan: String,
    jarakMeter: Double,
): String {
    val jarak = formatJarakUcapan(jarakMeter)
    val ke = if (namaJalan.isNotBlank()) " ke $namaJalan" else ""
    return when (jenis) {
        JenisManuver.MULAI -> "Mulai perjalanan, lurus$ke"
        JenisManuver.LURUS -> "$jarak lagi, lurus terus$ke"
        JenisManuver.BELOK_KANAN -> "$jarak lagi, belok kanan$ke"
        JenisManuver.BELOK_KIRI -> "$jarak lagi, belok kiri$ke"
        JenisManuver.AGAK_KANAN -> "$jarak lagi, agak ke kanan$ke"
        JenisManuver.AGAK_KIRI -> "$jarak lagi, agak ke kiri$ke"
        JenisManuver.TAJAM_KANAN -> "$jarak lagi, tajam ke kanan$ke"
        JenisManuver.TAJAM_KIRI -> "$jarak lagi, tajam ke kiri$ke"
        JenisManuver.PUTAR_BALIK -> "$jarak lagi, putar balik$ke"
        JenisManuver.BUNDARAN -> "$jarak lagi, masuk bundaran lalu ambil jalan keluar$ke"
        JenisManuver.GABUNG -> "$jarak lagi, gabung ke jalan$ke"
        JenisManuver.AMBIL_JALAN -> "$jarak lagi, ambil jalur$ke"
        JenisManuver.TIBA -> "Tujuan kamu sudah dekat$ke"
        JenisManuver.LAINNYA -> "$jarak lagi, lanjutkan perjalanan$ke"
    }
}

/** "750 meter" / "1,2 kilometer" — untuk diucapkan. */
fun formatJarakUcapan(meter: Double): String {
    if (meter < 1000) {
        val bulat = (meter / 10).toInt() * 10
        return "$bulat meter"
    }
    return String.format(Locale.US, "%.1f", meter / 1000).replace('.', ',') + " kilometer"
}

/** "750 m" / "1,2 km" — untuk ditampilkan di layar. */
fun formatJarakPendek(meter: Double): String =
    if (meter < 1000) "${meter.toInt()} m"
    else String.format(Locale.US, "%.1f", meter / 1000).replace('.', ',') + " km"

/**
 * Estimasi waktu tempuh per moda.
 *
 * OSRM hanya punya profil kendaraan, jadi kecepatan jalan kaki & motor
 * dihitung dari jarak dengan asumsi kecepatan khas dalam kota. Angka ini
 * estimasi, bukan hasil mesin rute.
 */
object EstimasiPerjalanan {

    private const val METER_PER_DETIK_JALAN = 1.25 // ±4,5 km/jam
    private const val METER_PER_DETIK_MOTOR = 6.5 // ±23 km/jam
    private const val METER_PER_DETIK_MOBIL = 5.5 // ±20 km/jam

    fun detik(meter: Double, mode: TransportMode): Double = when (mode) {
        TransportMode.WALK -> meter / METER_PER_DETIK_JALAN
        TransportMode.MOTOR -> meter / METER_PER_DETIK_MOTOR
        TransportMode.CAR -> meter / METER_PER_DETIK_MOBIL
    }

    /** "5 mnt" dari durasi mesin rute (detik). */
    fun teksDariDetik(detik: Double): String {
        val menit = (detik / 60).toInt().coerceAtLeast(1)
        return if (menit < 60) "$menit mnt" else "${menit / 60} jam ${menit % 60}"
    }

    /** "5 menit" / "1 jam 5 menit" dari durasi mesin rute (detik). */
    fun teksPanjangDariDetik(detik: Double): String {
        val menit = (detik / 60).toInt().coerceAtLeast(1)
        return if (menit < 60) "$menit menit" else "${menit / 60} jam ${menit % 60} menit"
    }

    /** "5 mnt" untuk tombol mode. */
    fun teksPendek(meter: Double, mode: TransportMode): String {
        val menit = (detik(meter, mode) / 60).toInt().coerceAtLeast(1)
        return if (menit < 60) "$menit mnt" else "${menit / 60} jam ${menit % 60}"
    }

    /** "5 menit" / "1 jam 5 menit" untuk ringkasan ETA. */
    fun teksPanjang(meter: Double, mode: TransportMode): String {
        val menit = (detik(meter, mode) / 60).toInt().coerceAtLeast(1)
        return if (menit < 60) "$menit menit" else "${menit / 60} jam ${menit % 60} menit"
    }
}
