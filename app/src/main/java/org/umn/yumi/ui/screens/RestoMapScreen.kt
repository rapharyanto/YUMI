package org.umn.yumi.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.ReferensiLokasi
import org.umn.yumi.data.model.haversineKm
import org.umn.yumi.data.repository.RouteRepository
import org.umn.yumi.data.repository.RouteResult
import org.umn.yumi.data.repository.formatDurasi
import org.umn.yumi.data.repository.formatJarak
import androidx.compose.runtime.rememberCoroutineScope

/** Titik user. Kalau GPS belum tersedia, pakai kampus UMN sebagai acuan. */
private data class UserPos(val lat: Double, val lng: Double, val dariGps: Boolean)

@Composable
fun RestoMapScreen(
    restos: List<Restaurant>,
    selected: Restaurant?,
    onSelect: (Restaurant?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var userPos by remember {
        mutableStateOf(UserPos(ReferensiLokasi.LAT, ReferensiLokasi.LNG, false))
    }
    var route by remember { mutableStateOf<RouteResult?>(null) }
    var routeError by remember { mutableStateOf<String?>(null) }
    var loadingRoute by remember { mutableStateOf(false) }
    var mapView by remember { mutableStateOf<MapView?>(null) }

    // Izin lokasi
    val izinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        if (hasil.values.any { it }) ambilLokasi(context) { userPos = it }
    }

    LaunchedEffect(Unit) {
        val punya = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (punya) ambilLokasi(context) { userPos = it }
        else izinLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        )
    }

    // Hitung ulang rute tiap resto atau posisi user berubah
    LaunchedEffect(selected, userPos) {
        route = null
        routeError = null
        val tujuan = selected ?: return@LaunchedEffect
        val lat = tujuan.lat ?: return@LaunchedEffect
        val lng = tujuan.lng ?: return@LaunchedEffect
        loadingRoute = true
        try {
            route = RouteRepository().getRoute(userPos.lat, userPos.lng, lat, lng, org.umn.yumi.data.model.TransportMode.CAR)
        } catch (e: Exception) {
            // Gagal OSRM: tampilkan garis lurus supaya arah tetap terlihat
            routeError = "Rute jalan tidak tersedia, menampilkan garis lurus."
            route = RouteResult(
                points = listOf(GeoPoint(userPos.lat, userPos.lng), GeoPoint(lat, lng)),
                distanceMeters = haversineKm(userPos.lat, userPos.lng, lat, lng) * 1000,
                durationSeconds = 0.0,
            )
        } finally {
            loadingRoute = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    Configuration.getInstance().userAgentValue = "YUMI-UAS/1.0 (student project)"
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(15.0)
                        controller.setCenter(GeoPoint(ReferensiLokasi.LAT, ReferensiLokasi.LNG))
                        mapView = this
                    }
                },
                update = { map ->
                    map.overlays.clear()

                    // Garis rute biru
                    route?.let { r ->
                        map.overlays.add(Polyline().apply {
                            setPoints(r.points)
                            outlinePaint.color = android.graphics.Color.parseColor("#1E88E5")
                            outlinePaint.strokeWidth = 12f
                        })
                    }

                    // Titik user
                    map.overlays.add(Marker(map).apply {
                        position = GeoPoint(userPos.lat, userPos.lng)
                        title = if (userPos.dariGps) "Lokasi kamu" else "Perkiraan (UMN)"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    })

                    // Marker resto
                    restos.forEach { resto ->
                        val lat = resto.lat ?: return@forEach
                        val lng = resto.lng ?: return@forEach
                        map.overlays.add(Marker(map).apply {
                            position = GeoPoint(lat, lng)
                            title = resto.name
                            snippet = resto.category
                            setOnMarkerClickListener { _, _ ->
                                onSelect(resto)
                                true
                            }
                        })
                    }
                    map.invalidate()
                },
            )

            DisposableEffect(Unit) {
                onDispose { mapView?.onDetach() }
            }
        }

        // Panel info resto terpilih + ringkasan rute
        selected?.let { resto ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(resto.name, style = MaterialTheme.typography.titleMedium)
                Text(resto.address ?: resto.location, style = MaterialTheme.typography.bodySmall)
                Text("Rating ${resto.ratingText} • ${resto.priceText}", style = MaterialTheme.typography.bodySmall)

                when {
                    loadingRoute -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp))
                        Text("Menghitung rute…")
                    }
                    route != null -> Text(
                        "${formatJarak(route!!.distanceMeters)}" +
                            if (route!!.durationSeconds > 0) " • ${formatDurasi(route!!.durationSeconds)}" else "",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                routeError?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (!userPos.dariGps) {
                    Text(
                        "Lokasi GPS belum aktif, rute dihitung dari kampus UMN.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Button(onClick = { onSelect(null) }) { Text("Tutup") }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun ambilLokasi(context: android.content.Context, onDapat: (UserPos) -> Unit) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { loc ->
            if (loc != null) onDapat(UserPos(loc.latitude, loc.longitude, true))
        }
}
