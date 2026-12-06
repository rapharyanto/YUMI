package org.umn.yumi.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.umn.yumi.data.model.ReferensiLokasi

/**
 * Posisi perangkat user.
 *
 * [dariGps] = false berarti GPS belum memberi hasil (izin ditolak / belum ada fix),
 * sehingga aplikasi memakai titik acuan UMN sebagai cadangan supaya layar tetap jalan.
 *
 * [arah], [kecepatan], dan [akurasi] hanya terisi kalau datang dari GPS
 * sungguhan. Ketiganya dipakai layar navigasi FASE 2: arah untuk memutar
 * peta, kecepatan untuk memutuskan apakah arah GPS masih layak dipercaya.
 */
data class PosisiUser(
    val lat: Double = ReferensiLokasi.LAT,
    val lng: Double = ReferensiLokasi.LNG,
    val dariGps: Boolean = false,
    /** Bearing dari GPS (derajat, 0 = utara). Null kalau perangkat tidak memberi. */
    val arah: Float? = null,
    /** Kecepatan (m/s) menurut GPS. */
    val kecepatan: Double = 0.0,
    /** Akurasi horizontal (meter). Makin kecil makin bagus. */
    val akurasi: Float = 0f,
) {
    val label: String
        get() = if (dariGps) "GPS aktif" else "GPS belum aktif, memakai titik UMN"
}

/** Cek izin lokasi tanpa meminta. */
fun punyaIzinLokasi(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Minta izin lokasi (sekali) lalu ambil satu posisi terbaru.
 *
 * Dipakai bersama oleh layar Nearby, Peta, dan Voice AI supaya logika GPS
 * tidak diduplikasi di tiap layar.
 */
@Composable
fun rememberPosisiUser(): PosisiUser {
    val context = LocalContext.current
    var posisi by remember { mutableStateOf(PosisiUser()) }

    val mintaIzin = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        if (hasil.values.any { it }) ambilPosisiSekali(context) { posisi = it }
    }

    LaunchedEffect(Unit) {
        if (punyaIzinLokasi(context)) {
            ambilPosisiSekali(context) { posisi = it }
        } else {
            mintaIzin.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }
    return posisi
}

/**
 * Ikuti posisi user secara berkala selama [aktif].
 *
 * Selama navigasi FASE 2 berjalan, [intervalMs] diturunkan (mis. 1 detik)
 * supaya panah dan angka jarak ikut bergerak mulus seperti aplikasi
 * navigasi sungguhan. Di luar navigasi cukup 3 detik supaya baterai awet.
 * Callback otomatis dilepas saat [aktif] jadi false atau layar ditutup.
 */
@SuppressLint("MissingPermission")
@Composable
fun LacakPosisiUser(
    aktif: Boolean,
    intervalMs: Long = 3_000L,
    onPosisi: (PosisiUser) -> Unit,
) {
    val context = LocalContext.current
    val callbackTerbaru by rememberUpdatedState(onPosisi)

    DisposableEffect(aktif, intervalMs, context) {
        if (!aktif || !punyaIzinLokasi(context)) {
            onDispose { }
        } else {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val permintaan = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                intervalMs,
            )
                // Jarak minimum antar update = 0 supaya saat jalan kaki pun
                // posisi tetap mengalir (default 10 m membuat panah diam saja
                // padahal user sudah bergerak).
                .setMinUpdateDistanceMeters(0f)
                .setMinUpdateIntervalMillis((intervalMs / 2).coerceAtLeast(500L))
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(hasil: LocationResult) {
                    hasil.lastLocation?.let { callbackTerbaru(it.kePosisiUser()) }
                }
            }
            client.requestLocationUpdates(permintaan, callback, Looper.getMainLooper())
            onDispose { client.removeLocationUpdates(callback) }
        }
    }
}

/** Ubah [Location] Android jadi [PosisiUser] — sekaligus bawa bearing & speed. */
private fun Location.kePosisiUser(): PosisiUser = PosisiUser(
    lat = latitude,
    lng = longitude,
    dariGps = true,
    arah = if (hasBearing()) bearing else null,
    kecepatan = if (hasSpeed()) speed.toDouble() else 0.0,
    akurasi = if (hasAccuracy()) accuracy else 0f,
)

@SuppressLint("MissingPermission")
private fun ambilPosisiSekali(context: Context, onDapat: (PosisiUser) -> Unit) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                onDapat(loc.kePosisiUser())
            } else {
                // getCurrentLocation bisa null kalau belum ada fix baru; coba lokasi terakhir.
                client.lastLocation.addOnSuccessListener { terakhir ->
                    if (terakhir != null) {
                        onDapat(terakhir.kePosisiUser())
                    }
                }
            }
        }
}
