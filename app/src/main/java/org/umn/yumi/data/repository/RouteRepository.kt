package org.umn.yumi.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import org.umn.yumi.data.model.TransportMode
import java.net.HttpURLConnection
import java.net.URL

/** Hasil satu rute dari OSRM. */
data class RouteResult(
    val points: List<GeoPoint>,
    val distanceMeters: Double,
    val durationSeconds: Double,
)

/**
 * Rute jalan dari OSRM (server demo publik, gratis, tanpa API key).
 *
 * Profil: OSRM demo hanya punya "driving" yang andal. Untuk WALK/MOTOR
 * tetap dipakai driving sebagai pendekatan, karena server demo tidak
 * menyediakan profil lain. Catatan ini juga ditampilkan di UI.
 */
class RouteRepository {

    suspend fun getRoute(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
        mode: TransportMode,
    ): RouteResult = withContext(Dispatchers.IO) {
        // OSRM memakai urutan lng,lat
        val url = URL(
            "https://router.project-osrm.org/route/v1/driving/" +
                "$fromLng,$fromLat;$toLng,$toLat" +
                "?overview=full&geometries=geojson"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "YUMI-UAS/1.0 (student project)")
        }
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            if (json.optString("code") != "Ok") {
                error("OSRM: ${json.optString("code")}")
            }
            val route = json.getJSONArray("routes").getJSONObject(0)
            val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
            val points = List(coords.length()) { i ->
                val c = coords.getJSONArray(i)
                GeoPoint(c.getDouble(1), c.getDouble(0))
            }
            RouteResult(
                points = points,
                distanceMeters = route.getDouble("distance"),
                durationSeconds = route.getDouble("duration"),
            )
        } finally {
            conn.disconnect()
        }
    }
}

/** "450 m" / "1.2 km" */
fun formatJarak(meter: Double): String =
    if (meter < 1000) "${meter.toInt()} m" else String.format(java.util.Locale.US, "%.1f km", meter / 1000)

/** "5 menit" / "1 jam 5 menit" */
fun formatDurasi(detik: Double): String {
    val menit = (detik / 60).toInt().coerceAtLeast(1)
    return if (menit < 60) "$menit menit" else "${menit / 60} jam ${menit % 60} menit"
}
