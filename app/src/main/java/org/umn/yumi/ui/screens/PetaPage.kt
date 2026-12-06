package org.umn.yumi.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.umn.yumi.R
import org.umn.yumi.data.model.RentangHarga
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.ui.components.TopNavBar
import org.umn.yumi.ui.theme.OnSurface
import org.umn.yumi.ui.theme.PrimaryAccent
import org.umn.yumi.ui.theme.PrimaryContainer
import org.umn.yumi.ui.theme.SurfaceBackground
import org.umn.yumi.ui.viewmodel.PetaUiState
import org.umn.yumi.ui.viewmodel.PetaViewModel
import java.util.Locale

// ------------------------------------------------------------------ palet
private val PinCoral = PrimaryContainer // #FF6B4A
private val PinTepi = Color(0x4DE1BFB8) // rgba(225,191,184,0.3)
private val ChipTepi = Color(0x66E1BFB8) // rgba(225,191,184,0.4)
private val ChipAktifBg = Color(0xFFFFDAD2)
private val PetaAbu = Color(0xFFEDE7DF)

/** Bitmap pin + titik jangkar vertikal (0..1) supaya koordinat pas di tengah pil. */
private data class PinIkon(val drawable: Drawable, val anchorY: Float)

/**
 * Peta Page — punya dua fase dalam satu layar:
 *
 *  FASE DEFAULT (belum ada resto dipilih)
 *   - header atas (logo YUMI + kecamatan user + foto profil) yang sama dengan Beranda,
 *   - bar chip filter melayang di atas peta (gaya sama dengan halaman Nearby),
 *   - pin resto berbentuk pil: lingkaran coral + rating, plus label nama,
 *   - tombol bulat "Pusatkan lokasi" di kanan bawah,
 *   - titik biru-hijau posisi user dengan halo.
 *
 *  FASE DETAIL (user mengetuk salah satu pin)
 *   - sheet detail resto di bawah ([SheetDetailResto]) sesuai CSS,
 *   - tombol back di kiri atas untuk kembali ke fase default,
 *   - header, chip filter, dan tombol pusatkan lokasi TETAP ada.
 *
 * Pin yang tampil SELALU berasal dari tabel `restaurants`; chip filter
 * menyaring data asli itu, bukan data contoh. Tanpa chip aktif = semua resto
 * di database muncul.
 */
@Composable
fun PetaPage(
    onProfilClick: () -> Unit = {},
    onBukaResto: (Int) -> Unit = {},
    onBukaRute: (Int) -> Unit = {},
    viewModel: PetaViewModel = viewModel(),
) {
    val context = LocalContext.current

    var peta by remember { mutableStateOf<MapView?>(null) }
    var tampilDialogHarga by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(16.0) }
    var sudahPusat by remember { mutableStateOf(false) }

    // Izin lokasi + satu fix pertama (rememberPosisiUser yang meminta izin),
    // lalu pembaruan berkala supaya titik user ikut bergerak.
    val posisi = rememberPosisiUser()
    LaunchedEffect(posisi.lat, posisi.lng, posisi.dariGps) {
        viewModel.updateUserLocation(posisi.lat, posisi.lng)
    }
    LacakPosisiUser(aktif = true, intervalMs = 4_000L) { p ->
        viewModel.updateUserLocation(p.lat, p.lng)
    }

    val daftar = viewModel.daftarPeta()
    val terpilih = viewModel.restoTerpilih

    // Label nama muncul saat user zoom-in (seperti GMaps) atau saat pin dipilih.
    val tampilLabel = zoom >= 17.0 || terpilih != null

    // Bitmap pin di-cache: ganti filter/pilihan tidak perlu menggambar ulang semua.
    val cachePin = remember { mutableMapOf<String, PinIkon>() }

    // ------------------------------------------------------------------ pin
    // userLat/userLng ikut jadi kunci supaya titik user ikut bergerak saat GPS
    // memberi posisi baru (bitmap pin sudah di-cache, jadi murah).
    LaunchedEffect(peta, daftar, terpilih?.id, tampilLabel, viewModel.userLat, viewModel.userLng) {
        val m = peta ?: return@LaunchedEffect
        m.overlays.clear()

        daftar.forEach { resto ->
            val lat = resto.lat ?: return@forEach
            val lng = resto.lng ?: return@forEach
            val dipilih = resto.id == terpilih?.id
            val ikon = cachePin.getOrPut("${resto.id}|$dipilih|$tampilLabel") {
                pinResto(context, resto.name, resto.rating, dipilih, tampilLabel)
            }

            m.overlays.add(Marker(m).apply {
                position = GeoPoint(lat, lng)
                icon = ikon.drawable
                setAnchor(Marker.ANCHOR_CENTER, ikon.anchorY)
                setInfoWindow(null)
                setOnMarkerClickListener { _, _ ->
                    // Ketuk pin = pilih (pin jadi coral + kamera mendekat).
                    // Detail resto dibuka lewat pill nama di kiri bawah;
                    // fase "Peta Detail" nanti akan menggantikan ini dengan sheet.
                    viewModel.pilihResto(resto)
                    true
                }
            })
        }

        // Titik user digambar paling akhir = paling atas.
        m.overlays.add(Marker(m).apply {
            position = GeoPoint(viewModel.userLat, viewModel.userLng)
            icon = titikUserDrawable(context)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
        })

        m.invalidate()
    }

    // Kamera mengikuti zoom user (dipakai untuk memutuskan tampil-tidaknya label).
    DisposableEffect(peta) {
        val m = peta
        if (m == null) {
            onDispose { }
        } else {
            val pendengar = object : MapListener {
                override fun onScroll(event: ScrollEvent): Boolean = false
                override fun onZoom(event: ZoomEvent): Boolean {
                    zoom = m.zoomLevelDouble
                    return false
                }
            }
            m.addMapListener(pendengar)
            m.onResume()
            onDispose {
                m.removeMapListener(pendengar)
                runCatching { m.onPause() }
            }
        }
    }

    // Pusatkan sekali saja ke posisi user begitu GPS memberi angka.
    LaunchedEffect(peta, viewModel.dariGps) {
        val m = peta ?: return@LaunchedEffect
        if (!sudahPusat && viewModel.dariGps) {
            m.controller.setZoom(16.5)
            m.controller.setCenter(GeoPoint(viewModel.userLat, viewModel.userLng))
            zoom = 16.5
            sudahPusat = true
        }
    }

    // Pin dipilih -> kamera ikut mendekat.
    LaunchedEffect(terpilih?.id) {
        val r = terpilih ?: return@LaunchedEffect
        val lat = r.lat ?: return@LaunchedEffect
        val lng = r.lng ?: return@LaunchedEffect
        peta?.controller?.animateTo(GeoPoint(lat, lng))
    }

    // Tombol back sistem: tutup fase detail dulu sebelum keluar layar Peta.
    BackHandler(enabled = terpilih != null) { viewModel.pilihResto(null) }

    // --------------------------------------------------------- dialog harga
    if (tampilDialogHarga) {
        AlertDialog(
            onDismissRequest = { tampilDialogHarga = false },
            title = { Text("Rentang harga", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    RentangHarga.values().forEach { rentang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = viewModel.rentangHarga == rentang,
                                onClick = {
                                    viewModel.pilihRentangHarga(rentang)
                                    tampilDialogHarga = false
                                },
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(rentang.label, fontSize = 14.sp, color = OnSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tampilDialogHarga = false }) { Text("Tutup") }
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
    ) {
        // Tinggi sheet: 477dp sesuai CSS, tapi minimal peta 260dp tetap terlihat.
        val tinggiSheet = minOf(477.dp, (maxHeight - 95.dp - 260.dp).coerceAtLeast(300.dp))

        Column(modifier = Modifier.fillMaxSize()) {
            TopNavBar(onProfilClick = onProfilClick)

            Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                // osmdroid menggambar ulang di luar batas MapView saat zoom /
                // invalidate. Tanpa clipToBounds, peta menimpa header merah
                // (logo + chip lokasi + avatar) yang ada di atasnya.
                .clipToBounds()
                .background(PetaAbu)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
                factory = { ctx ->
                    Configuration.getInstance().userAgentValue = "YUMI-UAS/1.0 (student project)"
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        // Pinch dua jari = zoom in/out, persis Google Maps.
                        // Tombol +/− bawaan osmdroid dimatikan karena desain
                        // tidak memakainya; cubit & double-tap sudah cukup.
                        setMultiTouchControls(true)
                        setBuiltInZoomControls(false)
                        setTilesScaledToDpi(true)
                        setUseDataConnection(true)
                        minZoomLevel = 4.0
                        maxZoomLevel = 20.0
                        controller.setZoom(16.0)
                        controller.setCenter(GeoPoint(viewModel.userLat, viewModel.userLng))
                        peta = this
                    }
                },
                // Semua overlay diurus LaunchedEffect di atas. Memanggil
                // overlays.clear()/invalidate() di sini memicu loop layout
                // yang bikin aplikasi "not responding".
                update = { },
            )

            // ------------------------------------------------ chip filter
            // Tanpa scrim/gradient di belakangnya: chip langsung mengambang
            // di atas peta sesuai revisi desain.
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    // Fase detail: baris chip digeser ke kanan supaya tidak
                    // menabrak tombol back di kiri atas.
                    contentPadding = PaddingValues(
                        start = if (terpilih != null) 66.dp else 16.dp,
                        end = 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        ChipPeta(
                            label = "Buka Sekarang",
                            ikon = R.drawable.ic_jam_buka,
                            aktif = viewModel.bukaSekarang,
                            onClick = viewModel::toggleBukaSekarang,
                        )
                    }
                    item {
                        ChipPeta(
                            label = "Rating 4.5+",
                            ikon = R.drawable.ic_bintang_rating,
                            aktif = viewModel.ratingTinggi,
                            onClick = viewModel::toggleRatingTinggi,
                        )
                    }
                    item {
                        ChipPeta(
                            label = "Halal",
                            ikon = R.drawable.ic_halal,
                            aktif = viewModel.hanyaHalal,
                            onClick = viewModel::toggleHalal,
                        )
                    }
                    item {
                        ChipPeta(
                            label = if (viewModel.rentangHarga == RentangHarga.SEMUA) {
                                "Harga"
                            } else {
                                viewModel.rentangHarga.label
                            },
                            ikon = R.drawable.ic_harga,
                            aktif = viewModel.rentangHarga != RentangHarga.SEMUA,
                            onClick = { tampilDialogHarga = true },
                        )
                    }
                    if (viewModel.adaFilterAktif) {
                        item {
                            ChipPeta(
                                label = "Reset",
                                ikon = null,
                                aktif = false,
                                onClick = viewModel::resetFilter,
                            )
                        }
                    }
                }
            }

            // ------------------------------------------- tombol back (fase detail)
            // Selalu ada di kiri atas saat sebuah resto dipilih, dan membawa
            // user kembali ke peta default (pilihan dilepas).
            if (terpilih != null) {
                Surface(
                    onClick = { viewModel.pilihResto(null) },
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, PinTepi),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 10.dp)
                        .size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke peta",
                            tint = OnSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // ------------------------------------------------- status pemuatan
            when {
                viewModel.uiState is PetaUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PinCoral)
                    }
                }

                daftar.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.97f),
                            shadowElevation = 6.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Tidak ada resto yang cocok",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Coba longgarkan filter atau geser peta.",
                                    fontSize = 12.sp,
                                    color = OnSurface.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center,
                                )
                                if (viewModel.adaFilterAktif) {
                                    Spacer(Modifier.height(8.dp))
                                    TextButton(onClick = viewModel::resetFilter) {
                                        Text("Reset filter", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ------------------------------ status galat / jumlah resto di peta
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    viewModel.pesanGalat != null -> {
                        Surface(
                            onClick = viewModel::segarkan,
                            shape = RoundedCornerShape(9999.dp),
                            color = Color(0xFFFFDAD6),
                            border = BorderStroke(1.dp, Color(0xFFBA1A1A).copy(alpha = 0.3f)),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Data offline — ketuk untuk coba lagi",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF93000A),
                                )
                            }
                        }
                    }

                    // Fase detail: info resto sudah tampil lengkap di sheet,
                    // jadi chip jumlah resto disembunyikan.
                    terpilih == null && viewModel.uiState is PetaUiState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(9999.dp),
                            color = Color.White.copy(alpha = 0.95f),
                            border = BorderStroke(1.dp, PinTepi),
                            shadowElevation = 2.dp,
                            modifier = Modifier.height(30.dp),
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${daftar.size} resto di peta",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnSurface,
                                )
                            }
                        }
                    }
                }
            }

            // ------------------------------------------------- tombol pusatkan
            Surface(
                onClick = {
                    val m = peta ?: return@Surface
                    m.controller.animateTo(GeoPoint(viewModel.userLat, viewModel.userLng))
                    m.controller.setZoom(16.5)
                },
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, PinTepi),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Pusatkan ke lokasi saya",
                        tint = OnSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            }

            // ------------------------------------------------ FASE DETAIL
            // Sheet detail mengikuti CSS; tingginya dibatasi supaya peta di
            // atasnya tetap menyisakan ruang untuk pin + tombol pusatkan.
            if (terpilih != null) {
                SheetDetailResto(
                    resto = terpilih,
                    userLat = viewModel.userLat,
                    userLng = viewModel.userLng,
                    onRute = { onBukaRute(terpilih.id) },
                    onDetail = { onBukaResto(terpilih.id) },
                    modifier = Modifier.height(tinggiSheet),
                )
            }
        }
    }
}

// =====================================================================
// Komponen kecil
// =====================================================================

/** Chip filter bergaya desain Peta: pink lembut saat aktif, putih saat tidak. */
@Composable
private fun ChipPeta(
    label: String,
    ikon: Int?,
    aktif: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9999.dp),
        color = if (aktif) ChipAktifBg else Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, if (aktif) PinCoral else ChipTepi),
        shadowElevation = 1.dp,
        modifier = Modifier.height(36.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (ikon != null) {
                Image(
                    painter = painterResource(id = ikon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(if (aktif) PrimaryAccent else OnSurface),
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (aktif) PrimaryAccent else OnSurface,
                maxLines = 1,
            )
        }
    }
}

// =====================================================================
// Penggambar pin & titik user (Canvas Android -> Drawable osmdroid)
// =====================================================================

private const val CORAL_ARGB = 0xFFFF6B4A.toInt()
private const val TEKS_ARGB = 0xFF1C1A28.toInt()

/**
 * Pin resto berbentuk pil: lingkaran coral berisi ikon garpu-pisau + rating,
 * dan label nama di bawahnya.
 *
 * Saat [terpilih] warna dibalik (pil coral, lingkaran putih) persis seperti
 * desain, supaya pin yang aktif langsung terlihat.
 */
private fun pinResto(
    context: Context,
    nama: String,
    rating: Double,
    terpilih: Boolean,
    tampilNama: Boolean,
): PinIkon {
    val metrik = context.resources.displayMetrics
    val d = metrik.density
    val sp = metrik.scaledDensity

    val pad = 4f * d
    val diameter = 24f * d
    val gap = 6f * d
    val margin = 8f * d // ruang untuk bayangan supaya tidak terpotong
    val teksRating = String.format(Locale.US, "%.1f", rating)

    val catRating = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f * sp
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    val lebarRating = catRating.measureText(teksRating)
    val lebarPil = pad + diameter + gap + lebarRating + 10f * d
    val tinggiPil = diameter + 2f * pad

    val catNama = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10f * sp
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    val namaPendek = if (nama.length > 20) nama.take(19) + "…" else nama
    val padLabel = 8f * d
    val tinggiLabel = 16f * d
    val jarakLabel = 4f * d
    val lebarLabel = if (tampilNama) catNama.measureText(namaPendek) + padLabel * 2 else 0f

    val lebarIsi = maxOf(lebarPil, lebarLabel)
    val tinggiIsi = tinggiPil + if (tampilNama) jarakLabel + tinggiLabel else 0f

    val lebar = (lebarIsi + margin * 2).toInt().coerceAtLeast(1)
    val tinggi = (tinggiIsi + margin * 2).toInt().coerceAtLeast(1)

    val bmp = Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888)
    val kanvas = Canvas(bmp)
    kanvas.translate(margin, margin)

    // --- badan pil ---
    val kiriPil = (lebarIsi - lebarPil) / 2f
    val kotakPil = RectF(kiriPil, 0f, kiriPil + lebarPil, tinggiPil)
    val radiusPil = tinggiPil / 2f

    kanvas.drawRoundRect(kotakPil, radiusPil, radiusPil, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (terpilih) CORAL_ARGB else android.graphics.Color.WHITE
        setShadowLayer(6f * d, 0f, 2f * d, 0x33000000)
    })
    kanvas.drawRoundRect(kotakPil, radiusPil, radiusPil, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = if (terpilih) 2f * d else 1f * d
        color = if (terpilih) android.graphics.Color.WHITE else 0x4DE1BFB8
    })

    // --- lingkaran ikon ---
    val cx = kiriPil + pad + diameter / 2f
    val cy = tinggiPil / 2f
    kanvas.drawCircle(cx, cy, diameter / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (terpilih) android.graphics.Color.WHITE else CORAL_ARGB
    })

    ContextCompat.getDrawable(context, R.drawable.ic_pin_resto)?.mutate()?.let { ikon ->
        DrawableCompat.setTint(
            ikon,
            if (terpilih) CORAL_ARGB else android.graphics.Color.WHITE
        )
        val ukuran = 14f * d
        ikon.setBounds(
            (cx - ukuran / 2f).toInt(), (cy - ukuran / 2f).toInt(),
            (cx + ukuran / 2f).toInt(), (cy + ukuran / 2f).toInt(),
        )
        ikon.draw(kanvas)
    }

    // --- rating ---
    catRating.color = if (terpilih) android.graphics.Color.WHITE else TEKS_ARGB
    val baselineRating = cy - (catRating.ascent() + catRating.descent()) / 2f
    kanvas.drawText(teksRating, cx + diameter / 2f + gap, baselineRating, catRating)

    // --- label nama ---
    if (tampilNama) {
        val atasLabel = tinggiPil + jarakLabel
        val kotakLabel = RectF(
            (lebarIsi - lebarLabel) / 2f, atasLabel,
            (lebarIsi + lebarLabel) / 2f, atasLabel + tinggiLabel,
        )
        kanvas.drawRoundRect(kotakLabel, 4f * d, 4f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
            setShadowLayer(2f * d, 0f, 1f * d, 0x14000000)
        })
        catNama.color = TEKS_ARGB
        val x = (lebarIsi - catNama.measureText(namaPendek)) / 2f
        val y = atasLabel + tinggiLabel / 2f - (catNama.ascent() + catNama.descent()) / 2f
        kanvas.drawText(namaPendek, x, y, catNama)
    }

    return PinIkon(
        drawable = BitmapDrawable(context.resources, bmp),
        // Koordinat menempel di tengah PIL, bukan tengah bitmap (label
        // menambah tinggi bitmap di bawahnya).
        anchorY = (margin + tinggiPil / 2f) / tinggi.toFloat(),
    )
}

/** Titik posisi user: halo hijau transparan + inti hijau bergaris putih. */
private fun titikUserDrawable(context: Context): Drawable {
    val d = context.resources.displayMetrics.density
    val halo = 40f * d
    val inti = 20f * d
    val ukuran = halo.toInt().coerceAtLeast(1)

    val bmp = Bitmap.createBitmap(ukuran, ukuran, Bitmap.Config.ARGB_8888)
    val kanvas = Canvas(bmp)
    val tengah = ukuran / 2f

    kanvas.drawCircle(tengah, tengah, halo / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x806FFBBE.toInt() // rgba(111,251,190,0.5)
    })
    kanvas.drawCircle(tengah, tengah, inti / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    })
    kanvas.drawCircle(tengah, tengah, inti / 2f - 2f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF006C49.toInt() // #006C49
    })

    return BitmapDrawable(context.resources, bmp)
}
