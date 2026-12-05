package org.umn.yumi.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.umn.yumi.data.model.ReferensiLokasi

/**
 * Posisi perangkat user.
 *
 * [dariGps] = false berarti GPS belum memberi hasil (izin ditolak / belum ada fix),
 * sehingga aplikasi memakai titik acuan UMN sebagai cadangan supaya layar tetap jalan.
 */
data class PosisiUser(
    val lat: Double = ReferensiLokasi.LAT,
    val lng: Double = ReferensiLokasi.LNG,
    val dariGps: Boolean = false,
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

@SuppressLint("MissingPermission")
private fun ambilPosisiSekali(context: Context, onDapat: (PosisiUser) -> Unit) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                onDapat(PosisiUser(loc.latitude, loc.longitude, true))
            } else {
                // getCurrentLocation bisa null kalau belum ada fix baru; coba lokasi terakhir.
                client.lastLocation.addOnSuccessListener { terakhir ->
                    if (terakhir != null) {
                        onDapat(PosisiUser(terakhir.latitude, terakhir.longitude, true))
                    }
                }
            }
        }
}
