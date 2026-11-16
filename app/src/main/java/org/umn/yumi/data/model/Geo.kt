package org.umn.yumi.data.model

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Titik acuan perhitungan jarak.
 *
 * Header dan kartu "Titik Kamu Saat Ini" di NearbyTab masih hardcoded ke
 * Universitas Multimedia Nusantara. Sampai izin lokasi (ACCESS_FINE_LOCATION)
 * diimplementasikan, jarak dihitung dari titik tetap ini — bukan dari GPS.
 */
object ReferensiLokasi {
    // Universitas Multimedia Nusantara, Gading Serpong
    const val LAT = -6.2562
    const val LNG = 106.6186
    const val LABEL = "Universitas Multimedia Nusantara"
}

/** Jarak great-circle dalam km (rumus Haversine). */
fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

/**
 * "±450 m" atau "±2.2 km" — format yang dipakai kartu resto sekarang.
 * Mengembalikan "—" kalau resto tidak punya koordinat.
 */
fun Restaurant.jarakDari(
    lat: Double = ReferensiLokasi.LAT,
    lng: Double = ReferensiLokasi.LNG,
): String {
    val latResto = this.lat ?: return "\u2014"
    val lngResto = this.lng ?: return "\u2014"
    val km = haversineKm(lat, lng, latResto, lngResto)
    return if (km < 1.0) {
        "\u00b1" + (km * 1000).roundToInt().toString() + " m"
    } else {
        "\u00b1" + String.format(Locale.US, "%.1f km", km)
    }
}
