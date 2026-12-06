package org.umn.yumi.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Nama wilayah dari koordinat (reverse geocoding) memakai Nominatim — layanan
 * pencarian balik milik OpenStreetMap, gratis dan tanpa API key.
 *
 * Dipakai untuk dua hal di halaman rute:
 *  - chip lokasi di header: nama kecamatan posisi user sekarang
 *  - butir pertama ringkasan jalan: nama jalan tempat user berada
 */
class WilayahRepository {

    data class Wilayah(
        val kecamatan: String?,
        val jalan: String?,
    )

    private var kunciCache: String? = null
    private var nilaiCache: Wilayah? = null

    suspend fun cari(lat: Double, lng: Double): Wilayah? = withContext(Dispatchers.IO) {
        // Kunci dibulatkan ~11 m supaya geseran GPS kecil tidak memicu
        // permintaan baru (Nominatim membatasi 1 permintaan/detik).
        val kunci = String.format(Locale.US, "%.4f,%.4f", lat, lng)
        if (kunci == kunciCache) return@withContext nilaiCache

        val hasil = try {
            mintaNominatim(lat, lng)
        } catch (e: Exception) {
            null
        }
        if (hasil != null) {
            kunciCache = kunci
            nilaiCache = hasil
        }
        hasil
    }

    private fun mintaNominatim(lat: Double, lng: Double): Wilayah? {
        val url = URL(
            "https://nominatim.openstreetmap.org/reverse" +
                "?lat=$lat&lon=$lng&format=jsonv2&addressdetails=1&accept-language=id"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            // Nominatim menolak permintaan tanpa User-Agent yang jelas.
            setRequestProperty("User-Agent", "YUMI-UAS/1.0 (student project)")
        }
        try {
            val kode = conn.responseCode
            if (kode !in 200..299) return null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val alamat = json.optJSONObject("address") ?: return null

            // Urutan prioritas: di Indonesia, kecamatan biasanya muncul sebagai
            // municipality / city_district / suburb / village, tergantung daerah.
            val kecamatan = listOf(
                "municipality",
                "city_district",
                "suburb",
                "village",
                "town",
                "county",
                "city",
            ).firstNotNullOfOrNull { kunci ->
                alamat.optString(kunci).takeIf { it.isNotBlank() }
            }

            val jalan = listOf("road", "pedestrian", "residential", "footway", "path", "neighbourhood")
                .firstNotNullOfOrNull { kunci -> alamat.optString(kunci).takeIf { it.isNotBlank() } }

            return Wilayah(kecamatan = kecamatan, jalan = jalan)
        } finally {
            conn.disconnect()
        }
    }
}
