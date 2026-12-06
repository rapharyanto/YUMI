package org.umn.yumi.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.umn.yumi.R
import org.umn.yumi.data.model.ReferensiLokasi
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.model.haversineKm
import org.umn.yumi.data.model.jamBukaManusia
import org.umn.yumi.data.model.jarakDari
import org.umn.yumi.data.repository.Bagikan
import org.umn.yumi.data.repository.PencarianResto
import org.umn.yumi.data.repository.RouteRepository
import org.umn.yumi.data.repository.RouteResult
import org.umn.yumi.data.repository.formatDurasi
import org.umn.yumi.data.repository.formatJarak
import org.umn.yumi.ui.screens.homepage.LocalRestoImages
import org.umn.yumi.ui.theme.YumiBorder
import org.umn.yumi.ui.theme.YumiGreen
import org.umn.yumi.ui.theme.YumiGreenBG
import org.umn.yumi.ui.theme.YumiMutedText
import org.umn.yumi.ui.theme.YumiRatingYellow
import org.umn.yumi.ui.theme.YumiRed
import org.umn.yumi.ui.theme.YumiText
import org.umn.yumi.ui.theme.YumiTextDark
import org.umn.yumi.ui.viewmodel.NearbyViewModel
import kotlin.math.max
import kotlin.math.min

/** Titik user. Kalau GPS belum tersedia, pakai kampus UMN sebagai acuan. */
private data class UserPos(val lat: Double, val lng: Double, val dariGps: Boolean)

private enum class FilterPeta(val label: String) {
    SEMUA("Semua"),
    HALAL("Halal"),
    RESTORAN("Restoran"),
    KAFE("Kafe"),
    CEPAT_SAJI("Cepat Saji"),
}

@Composable
fun RestoMapScreen(
    restos: List<Restaurant>,
    selected: Restaurant?,
    onSelect: (Restaurant?) -> Unit,
    onBukaResto: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var userPos by remember {
        mutableStateOf(UserPos(ReferensiLokasi.LAT, ReferensiLokasi.LNG, false))
    }
    var sudahPusatkanGps by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filterAktif by remember { mutableStateOf(FilterPeta.SEMUA) }
    var modeTransport by remember { mutableStateOf(TransportMode.CAR) }

    var route by remember { mutableStateOf<RouteResult?>(null) }
    var routeError by remember { mutableStateOf<String?>(null) }
    var loadingRoute by remember { mutableStateOf(false) }
    var mapView by remember { mutableStateOf<MapView?>(null) }

    // Ikon pin custom sekali buat agar tampilan peta bersih & ringan.
    val ikonUser = remember(context) { buatIkonUser(context) }
    val ikonResto = remember(context) { buatIkonPin(context, android.graphics.Color.parseColor("#A51C1C"), besar = false) }
    val ikonTerpilih = remember(context) { buatIkonPin(context, android.graphics.Color.parseColor("#FF4500"), besar = true) }

    // Izin lokasi GPS
    val izinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        if (hasil.values.any { it }) {
            ambilLokasi(context) { pos ->
                userPos = pos
                if (!sudahPusatkanGps) {
                    sudahPusatkanGps = true
                    mapView?.controller?.animateTo(GeoPoint(pos.lat, pos.lng))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val punya = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (punya) {
            ambilLokasi(context) { pos ->
                userPos = pos
                if (!sudahPusatkanGps) {
                    sudahPusatkanGps = true
                    mapView?.controller?.animateTo(GeoPoint(pos.lat, pos.lng))
                }
            }
        } else {
            izinLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    // Sinkron lifecycle MapView supaya tile & memori aman saat ganti tab/background.
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView?.onDetach()
        }
    }

    // Saring resto berdasarkan filter chip & pencarian, lalu urutkan dari KM terdekat.
    val restoTersaring = remember(restos, query, filterAktif, userPos) {
        val byKategori = when (filterAktif) {
            FilterPeta.SEMUA -> restos
            FilterPeta.HALAL -> restos.filter { it.isHalal }
            FilterPeta.RESTORAN -> restos.filter { it.category.equals("Restoran", ignoreCase = true) }
            FilterPeta.KAFE -> restos.filter { it.category.equals("Kafe", ignoreCase = true) }
            FilterPeta.CEPAT_SAJI -> restos.filter { it.category.equals("Cepat Saji", ignoreCase = true) }
        }
        val byQuery = PencarianResto.saring(byKategori, query)
        NearbyViewModel.urutkanTerdekat(byQuery, userPos.lat, userPos.lng)
    }

    // Hitung ulang rute tiap resto terpilih atau posisi user berubah.
    LaunchedEffect(selected?.id, userPos) {
        route = null
        routeError = null
        val tujuan = selected ?: return@LaunchedEffect
        val lat = tujuan.lat ?: return@LaunchedEffect
        val lng = tujuan.lng ?: return@LaunchedEffect

        // Fokuskan kamera ke resto terpilih
        mapView?.let { map ->
            val north = max(userPos.lat, lat) + 0.004
            val south = min(userPos.lat, lat) - 0.004
            val east = max(userPos.lng, lng) + 0.004
            val west = min(userPos.lng, lng) - 0.004
            map.post {
                runCatching {
                    map.zoomToBoundingBox(BoundingBox(north, east, south, west), true, 120)
                }.onFailure {
                    map.controller.animateTo(GeoPoint(lat, lng))
                }
            }
        }

        loadingRoute = true
        try {
            route = RouteRepository().getRoute(
                userPos.lat,
                userPos.lng,
                lat,
                lng,
                TransportMode.CAR,
            )
        } catch (_: Exception) {
            routeError = "Rute jalan sedang sibuk, menampilkan garis arah langsung."
            route = RouteResult(
                points = listOf(GeoPoint(userPos.lat, userPos.lng), GeoPoint(lat, lng)),
                distanceMeters = haversineKm(userPos.lat, userPos.lng, lat, lng) * 1000,
                durationSeconds = 0.0,
            )
        } finally {
            loadingRoute = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // 1) Peta OpenStreetMap penuh
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                Configuration.getInstance().userAgentValue = "YUMI-UAS/1.0 (student project)"
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    minZoomLevel = 12.0
                    maxZoomLevel = 19.5
                    controller.setZoom(15.5)
                    controller.setCenter(GeoPoint(userPos.lat, userPos.lng))
                    mapView = this
                }
            },
            update = { map ->
                val tagState = listOf(
                    restoTersaring.map { it.id },
                    selected?.id,
                    userPos,
                    route?.points?.size,
                )
                if (map.tag == tagState) return@AndroidView
                map.tag = tagState

                map.overlays.clear()

                // Garis rute dengan ujung membulat & kontras jelas
                route?.let { r ->
                    map.overlays.add(Polyline().apply {
                        setPoints(r.points)
                        outlinePaint.color = android.graphics.Color.parseColor("#1A73E8")
                        outlinePaint.strokeWidth = 13f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        outlinePaint.isAntiAlias = true
                    })
                }

                // Marker resto yang tidak terpilih dulu (agar pin terpilih selalu paling depan)
                restoTersaring.forEach { resto ->
                    if (resto.id == selected?.id) return@forEach
                    val lat = resto.lat ?: return@forEach
                    val lng = resto.lng ?: return@forEach
                    map.overlays.add(Marker(map).apply {
                        position = GeoPoint(lat, lng)
                        title = resto.name
                        snippet = "${resto.category} • ★ ${resto.ratingText}"
                        icon = ikonResto
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            onSelect(resto)
                            true
                        }
                    })
                }

                // Pin resto terpilih paling menonjol
                selected?.let { resto ->
                    val lat = resto.lat
                    val lng = resto.lng
                    if (lat != null && lng != null) {
                        map.overlays.add(Marker(map).apply {
                            position = GeoPoint(lat, lng)
                            title = resto.name
                            snippet = "${resto.category} • ★ ${resto.ratingText}"
                            icon = ikonTerpilih
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            setOnMarkerClickListener { _, _ ->
                                onSelect(resto)
                                true
                            }
                        })
                    }
                }

                // Titik biru lokasi user paling depan
                map.overlays.add(Marker(map).apply {
                    position = GeoPoint(userPos.lat, userPos.lng)
                    title = if (userPos.dariGps) "Lokasi kamu sekarang" else "Lokasi acuan (UMN)"
                    icon = ikonUser
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                })

                map.invalidate()
            },
        )

        // 2) Bar Pencarian + Filter Kategori + Badge Status di bagian atas
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Kotak pencarian melayang putih bersih
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, YumiBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Cari",
                        tint = YumiRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Cari resto di peta (${restoTersaring.size} lokasi)...",
                                color = YumiMutedText,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                color = YumiText,
                                fontWeight = FontWeight.Medium,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus pencarian",
                            tint = YumiMutedText,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { query = "" },
                        )
                    }
                }
            }

            // Baris chip filter kategori + status GPS
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Pill status GPS ringkas
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, YumiBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (userPos.dariGps) Color(0xFF16A34A) else YumiRatingYellow)
                            )
                            Text(
                                text = if (userPos.dariGps) "GPS Aktif" else "Acuan UMN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = YumiTextDark,
                            )
                        }
                    }
                }

                items(FilterPeta.entries) { item ->
                    val aktif = filterAktif == item
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (aktif) YumiRed else Color.White,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, if (aktif) YumiRed else YumiBorder),
                        modifier = Modifier.clickable {
                            filterAktif = item
                        },
                    ) {
                        Text(
                            text = item.label,
                            color = if (aktif) Color.White else YumiTextDark,
                            fontSize = 12.sp,
                            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // 3) Tombol Kontrol Peta (Zoom +/- & Pusatkan ke Lokasi Saya) di sisi kanan
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TombolBulatPeta(
                icon = Icons.Default.Add,
                deskripsi = "Perbesar peta",
                tint = YumiText,
                onClick = { mapView?.controller?.zoomIn() },
            )
            TombolBulatPeta(
                icon = Icons.Default.Remove,
                deskripsi = "Perkecil peta",
                tint = YumiText,
                onClick = { mapView?.controller?.zoomOut() },
            )
            Spacer(Modifier.height(4.dp))
            TombolBulatPeta(
                icon = Icons.Default.MyLocation,
                deskripsi = "Ke lokasi saya",
                tint = if (userPos.dariGps) Color(0xFF1A73E8) else YumiRed,
                onClick = {
                    val punya = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (punya) {
                        ambilLokasi(context) { pos ->
                            userPos = pos
                            mapView?.controller?.setZoom(16.0)
                            mapView?.controller?.animateTo(GeoPoint(pos.lat, pos.lng))
                        }
                    } else {
                        izinLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        )
                    }
                    mapView?.controller?.animateTo(GeoPoint(userPos.lat, userPos.lng))
                },
            )
        }

        // 4) Area Bawah: Kartu Detail & Rute (kalau ada resto terpilih) ATAU Carousel Resto Terdekat
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
        ) {
            if (selected != null) {
                KartuRestoTerpilih(
                    resto = selected,
                    userPos = userPos,
                    route = route,
                    loadingRoute = loadingRoute,
                    routeError = routeError,
                    modeTransport = modeTransport,
                    onPilihMode = { modeTransport = it },
                    onTutup = { onSelect(null) },
                    onBukaDetail = { onBukaResto(selected.id) },
                    onBagikan = { Bagikan.kirim(context, selected) },
                    onBukaGoogleMaps = { bukaNavigasiGoogleMaps(context, selected) },
                )
            } else if (restoTersaring.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, YumiBorder),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = "Ketuk pin atau pilih resto terdekat (${restoTersaring.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = YumiTextDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(restoTersaring.take(12), key = { it.id }) { resto ->
                            KartuMiniPeta(
                                resto = resto,
                                userPos = userPos,
                                onClick = {
                                    onSelect(resto)
                                    val lat = resto.lat
                                    val lng = resto.lng
                                    if (lat != null && lng != null) {
                                        mapView?.controller?.setZoom(16.5)
                                        mapView?.controller?.animateTo(GeoPoint(lat, lng))
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TombolBulatPeta(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    deskripsi: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, YumiBorder),
        modifier = Modifier.size(42.dp),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = deskripsi,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun KartuMiniPeta(
    resto: Restaurant,
    userPos: UserPos,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, YumiBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        modifier = Modifier
            .width(235.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AsyncImage(
                model = resto.imageUrl ?: resto.localImageRes ?: LocalRestoImages.forName(resto.name) ?: gambarFallbackKategori(resto.category),
                contentDescription = resto.name,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = gambarFallbackKategori(resto.category)),
                error = painterResource(id = gambarFallbackKategori(resto.category)),
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF3F4F6)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = resto.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = YumiText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = YumiRatingYellow,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = resto.ratingText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = YumiText,
                    )
                    Text(
                        text = "• ${resto.jarakDari(userPos.lat, userPos.lng)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = YumiRed,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "${resto.category} • ${resto.priceText}",
                    fontSize = 10.sp,
                    color = YumiMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun KartuRestoTerpilih(
    resto: Restaurant,
    userPos: UserPos,
    route: RouteResult?,
    loadingRoute: Boolean,
    routeError: String?,
    modeTransport: TransportMode,
    onPilihMode: (TransportMode) -> Unit,
    onTutup: () -> Unit,
    onBukaDetail: () -> Unit,
    onBagikan: () -> Unit,
    onBukaGoogleMaps: () -> Unit,
) {
    // Estimasi durasi disesuaikan bila user pilih Jalan Kaki / Motor / Mobil.
    val durasiTampil = remember(route, modeTransport) {
        val r = route ?: return@remember null
        val jarakM = r.distanceMeters
        when (modeTransport) {
            TransportMode.CAR -> if (r.durationSeconds > 0) r.durationSeconds else (jarakM / 7.5)
            TransportMode.MOTOR -> if (r.durationSeconds > 0) r.durationSeconds * 0.78 else (jarakM / 9.5)
            TransportMode.WALK -> jarakM / 1.35
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, YumiBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Baris atas: Foto + Nama + Rating + Tutup
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = resto.imageUrl ?: resto.localImageRes ?: LocalRestoImages.forName(resto.name) ?: gambarFallbackKategori(resto.category),
                    contentDescription = resto.name,
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(id = gambarFallbackKategori(resto.category)),
                    error = painterResource(id = gambarFallbackKategori(resto.category)),
                    modifier = Modifier
                        .size(66.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF3F4F6)),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = resto.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = YumiText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = YumiRatingYellow,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = resto.ratingText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = YumiText,
                            )
                        }
                        Text(
                            text = "• ${resto.category}",
                            fontSize = 12.sp,
                            color = YumiMutedText,
                        )
                        if (resto.isHalal) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = YumiGreenBG,
                            ) {
                                Text(
                                    text = "Halal",
                                    color = YumiGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "${resto.priceText} • ${jamBukaManusia(resto.openingHours)}",
                        fontSize = 11.sp,
                        color = YumiTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = resto.address ?: resto.location,
                        fontSize = 11.sp,
                        color = YumiMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF3F4F6))
                        .clickable(onClick = onTutup),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = YumiTextDark,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Ringkasan rute + pilihan moda transportasi
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        when {
                            loadingRoute -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = YumiRed,
                                )
                                Text(
                                    text = "Menghitung rute...",
                                    fontSize = 12.sp,
                                    color = YumiTextDark,
                                )
                            }
                            route != null -> {
                                val jarakTeks = formatJarak(route.distanceMeters)
                                val waktuTeks = durasiTampil?.let { " • ${formatDurasi(it)}" } ?: ""
                                Text(
                                    text = "$jarakTeks$waktuTeks",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A73E8),
                                )
                                val sub = routeError
                                    ?: if (userPos.dariGps) "Dari lokasi GPS kamu" else "Acuan dari kampus UMN"
                                Text(
                                    text = sub,
                                    fontSize = 10.sp,
                                    color = YumiMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ChipModa(
                            icon = Icons.Default.DirectionsCar,
                            aktif = modeTransport == TransportMode.CAR,
                            onClick = { onPilihMode(TransportMode.CAR) },
                        )
                        ChipModa(
                            icon = Icons.Default.TwoWheeler,
                            aktif = modeTransport == TransportMode.MOTOR,
                            onClick = { onPilihMode(TransportMode.MOTOR) },
                        )
                        ChipModa(
                            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                            aktif = modeTransport == TransportMode.WALK,
                            onClick = { onPilihMode(TransportMode.WALK) },
                        )
                    }
                }
            }

            // Tombol aksi: Lihat Detail, Rute Google Maps, Bagikan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onBukaDetail,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YumiRed,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Lihat Detail",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = onBukaGoogleMaps,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, YumiRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = YumiRed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Google Maps",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, YumiBorder),
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(onClick = onBagikan),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Bagikan",
                            tint = YumiTextDark,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipModa(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    aktif: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (aktif) YumiRed else Color.White)
            .border(1.dp, if (aktif) YumiRed else YumiBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (aktif) Color.White else YumiMutedText,
            modifier = Modifier.size(16.dp),
        )
    }
}

private fun gambarFallbackKategori(category: String): Int = when (category) {
    "Kafe" -> R.drawable.kopi_nako_food
    "Cepat Saji" -> R.drawable.bakso_food
    else -> R.drawable.nasi_padang
}

private fun bukaNavigasiGoogleMaps(context: Context, resto: Restaurant) {
    val lat = resto.lat
    val lng = resto.lng
    val uri = if (lat != null && lng != null) {
        Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
    } else {
        Uri.parse(Bagikan.tautanPeta(resto.name, resto.address ?: resto.location))
    }
    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
}

/** Pin bundar-lancip custom warna YUMI dengan tepi putih agar kontras di peta OSM. */
private fun buatIkonPin(context: Context, warnaInt: Int, besar: Boolean): Drawable {
    val density = context.resources.displayMetrics.density
    val w = ((if (besar) 36 else 26) * density).toInt()
    val h = ((if (besar) 46 else 34) * density).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val cx = w / 2f
    val r = w * 0.39f
    val cy = r + 2f * density

    // Bayangan lembut di bawah ujung pin
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(55, 0, 0, 0)
    }
    canvas.drawOval(
        cx - r * 0.45f,
        h - 4f * density,
        cx + r * 0.45f,
        h - 1f * density,
        shadowPaint,
    )

    // Bentuk teardrop pin
    val path = Path().apply {
        addCircle(cx, cy, r, Path.Direction.CW)
        moveTo(cx - r * 0.85f, cy + r * 0.45f)
        lineTo(cx, h - 3f * density)
        lineTo(cx + r * 0.85f, cy + r * 0.45f)
        close()
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = warnaInt
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = (if (besar) 2.6f else 2f) * density
    }
    canvas.drawPath(path, fillPaint)
    canvas.drawPath(path, strokePaint)

    // Titik putih bersih di tengah pin
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(cx, cy, r * 0.36f, dotPaint)

    return BitmapDrawable(context.resources, bmp)
}

/** Titik lokasi user biru bergaya GPS dengan cincin putih & halo transparan. */
private fun buatIkonUser(context: Context): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (30 * density).toInt()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val c = size / 2f

    // Halo biru muda transparan
    canvas.drawCircle(
        c,
        c,
        c * 0.92f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(65, 26, 115, 232)
        },
    )
    // Cincin putih
    canvas.drawCircle(
        c,
        c,
        c * 0.52f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        },
    )
    // Inti biru GPS
    canvas.drawCircle(
        c,
        c,
        c * 0.38f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1A73E8")
        },
    )

    return BitmapDrawable(context.resources, bmp)
}

@SuppressLint("MissingPermission")
private fun ambilLokasi(context: Context, onDapat: (UserPos) -> Unit) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.lastLocation.addOnSuccessListener { loc ->
        if (loc != null) onDapat(UserPos(loc.latitude, loc.longitude, true))
    }
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { loc ->
            if (loc != null) onDapat(UserPos(loc.latitude, loc.longitude, true))
        }
}
