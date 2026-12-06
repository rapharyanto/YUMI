package org.umn.yumi.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.WindowManager
import androidx.compose.foundation.Canvas as CanvasCompose
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.navigasi.ArahHadap
import org.umn.yumi.data.navigasi.Belokan
import org.umn.yumi.data.navigasi.Kemajuan
import org.umn.yumi.data.navigasi.SumberArah
import org.umn.yumi.data.navigasi.formatDurasiNavigasi
import org.umn.yumi.data.navigasi.formatJamTiba
import org.umn.yumi.data.navigasi.formatJarakNavigasi
import org.umn.yumi.data.navigasi.formatKecepatan
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// =====================================================================
// FASE 2 — HUD NAVIGASI (turn-by-turn)
//
// Prinsip yang dipakai supaya rasanya seperti aplikasi navigasi sungguhan:
//
// 1. **Peta selalu heading-up**: peta diputar mengikuti arah perjalanan,
//    jadi jalan yang sedang ditempuh selalu menghadap ke atas layar.
// 2. **Panah user tidak bergerak dari tempatnya**: kamera digeser ke depan
//    searah perjalanan, sehingga posisi user selalu jatuh di satu titik
//    tetap (PUCK_FRAKSI). Ini yang membuat panah terasa "menempel" di jalan.
// 3. **Angka jarak dihitung sepanjang rute**, bukan garis lurus ke titik
//    belokan (lihat NavigasiEngine).
// 4. **Sentuhan peta diurus sendiri** (cubit = zoom, geser = lihat sekitar).
//    MapView-nya sendiri tidak menerima sentuhan, supaya tidak berebut
//    dengan kemiringan 3D di bawah ini.
// =====================================================================

/** Posisi panah user di layar, dalam pecahan tinggi layar. */
private const val PUCK_FRAKSI = 0.80f

// Pengaturan POV 3D. Ubah angka di sini kalau mau peta lebih/kurang miring.
private const val POV_MIRING = 40f
private const val POV_JARAK_KAMERA = 2.2f
private const val POV_SKALA_X = 1.40f
private const val POV_SKALA_Y = 2.40f

private val CoralUtama = Color(0xFFFF6B4A)
private val CoralTua = Color(0xFFAE3115)
private val HijauEta = Color(0xFF006C49)
private val MerahAkhiri = Color(0xFF93000A)
private val MerahAkhiriBg = Color(0xFFFFDAD6)
private val AbuPeta = Color(0xFFEDE7DF)
private val OnSurfaceText = Color(0xFF1C1A28)
private val OnSurfaceVariant = Color(0xFF59413C)

/**
 * Layar navigasi (FASE 2), tampil otomatis begitu user menekan
 * "Mulai Navigasi".
 *
 * Susunannya mengikuti pola aplikasi navigasi:
 * - kartu instruksi belok di atas (jarak besar + perintah + "lalu …"),
 * - peta penuh layar dengan panah user di bawah,
 * - tombol kompas / suara / lihat rute / pusatkan di sisi kanan,
 * - panel sisa waktu & jarak di bawah dengan tombol "Akhiri".
 */
@Composable
fun NavigasiHud(
    resto: Restaurant?,
    mode: TransportMode,
    kemajuan: Kemajuan?,
    belokan: List<Belokan>,
    titikRute: List<GeoPoint>,
    titikDilalui: List<GeoPoint>,
    titikTersisa: List<GeoPoint>,
    latUser: Double,
    lngUser: Double,
    heading: Float,
    sumberArah: SumberArah,
    kompasAkurasi: Int,
    kecepatan: Double,
    akurasiGps: Float,
    suaraAktif: Boolean,
    sedangRuteUlang: Boolean,
    onToggleSuara: () -> Unit,
    onAkhiri: () -> Unit,
) {
    val context = LocalContext.current

    // --- keadaan tampilan peta ---
    var ikut by remember { mutableStateOf(true) }        // kamera mengikuti user
    var hadapAtas by remember { mutableStateOf(true) }   // heading-up (bukan north-up)
    var miring by remember { mutableStateOf(true) }      // POV 3D
    var zoom by remember { mutableStateOf(18.0) }
    var peta by remember { mutableStateOf<MapView?>(null) }

    // Layar jangan mati selama navigasi — tanpa ini HP akan mengunci layar
    // di tengah perjalanan, persis masalah yang bikin aplikasi navigasi
    // terasa "tidak bisa dipakai".
    TetapHidup()

    val arahanSekarang = belokan.getOrNull(kemajuan?.indeksBelokan ?: 0)?.arahan
    val arahanBerikut = belokan.getOrNull((kemajuan?.indeksBelokan ?: 0) + 1)?.arahan

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbuPeta)
    ) {
        // ---------------------------------------------------------- peta
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .graphicsLayer {
                    if (miring) {
                        rotationX = POV_MIRING
                        cameraDistance = POV_JARAK_KAMERA * size.height
                        scaleX = POV_SKALA_X
                        scaleY = POV_SKALA_Y
                        // Titik putar = posisi panah user, jadi panah tetap
                        // pas di atas jalannya walaupun peta dimiringkan.
                        transformOrigin = TransformOrigin(0.5f, PUCK_FRAKSI)
                    }
                },
        ) {
            PetaNav(
                modifier = Modifier.fillMaxSize(),
                titikRute = titikRute,
                titikDilalui = titikDilalui,
                titikTersisa = titikTersisa,
                latUser = latUser,
                lngUser = lngUser,
                heading = heading,
                ikut = ikut,
                hadapAtas = hadapAtas,
                zoom = zoom,
                latResto = resto?.lat,
                lngResto = resto?.lng,
                namaResto = resto?.name,
                titikBelokan = arahanSekarang?.titik,
                onPetaSiap = { peta = it },
            )
        }

        // ------------------------------------------- panah posisi user
        // Digambar sebagai lapisan Compose (bukan marker peta) supaya selalu
        // tajam dan posisinya pasti — persis di titik putar kemiringan 3D.
        if (ikut && latUser != 0.0) {
            PanahUser(
                modifier = Modifier.fillMaxSize(),
                fraksi = PUCK_FRAKSI,
                rotasi = if (hadapAtas) 0f else heading,
                // Akurasi GPS (meter) diubah ke piksel layar memakai skala
                // peta saat ini, jadi lingkarannya benar-benar seukuran
                // ketelitian GPS — seperti lingkaran biru di Google Maps.
                akurasi = if (akurasiGps > 0f) {
                    (akurasiGps / meterPerPiksel(latUser, zoom))
                        .toFloat()
                        .coerceIn(0f, 160f)
                } else {
                    0f
                },
            )
        }

        // ---------------------------------------- lapisan gestur peta
        // Diletakkan SEBELUM kartu-kartu HUD, jadi tombol tetap bisa diklik.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        if (zoomChange != 1f) {
                            zoom = (zoom * zoomChange).coerceIn(15.0, 20.0)
                        }
                        if (pan.getDistance() > 2f) {
                            // Geser peta = user ingin melihat sekitar, jadi
                            // mode ikuti dimatikan sampai tombol pusatkan ditekan.
                            ikut = false
                            peta?.controller?.scrollBy(
                                (-pan.x).toInt(),
                                (-pan.y / (if (miring) POV_SKALA_Y else 1f)).toInt(),
                            )
                        }
                    }
                }
        )

        // ------------------------------------------------ kartu instruksi
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    // Baris utama: ikon belokan + jarak + perintah.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CoralUtama)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = ikonManuver(arahanSekarang?.jenis),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatJarakNavigasi(kemajuan?.jarakKeBelokanMeter ?: 0.0),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp,
                                color = Color.White,
                                maxLines = 1,
                            )
                            Text(
                                text = teksManuver(arahanSekarang?.jenis, arahanSekarang?.namaJalan),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Strip bawah: moda + "lalu …" (manuver sesudahnya).
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CoralTua)
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = ikonMode(mode),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = labelMode(mode),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.95f),
                            maxLines = 1,
                        )
                        if (arahanBerikut != null && arahanBerikut.jenis != arahanSekarang?.jenis) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "lalu",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.75f),
                            )
                            Icon(
                                imageVector = ikonManuver(arahanBerikut.jenis),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = arahanBerikut.namaJalan.ifBlank { "lurus" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        // Sumber arah: penanda kecil, meniru indikator kompas.
                        if (sumberArah == SumberArah.KOMPAS) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = "Arah dari kompas",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .rotate(-heading),
                            )
                        }
                    }
                }
            }

            // Pemberitahuan rute baru (keluar jalur).
            if (sedangRuteUlang) {
                Surface(
                    shape = RoundedCornerShape(9999.dp),
                    color = Color(0xFF1C1A28).copy(alpha = 0.92f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                        Text(
                            text = "Kamu keluar jalur — menghitung rute baru…",
                            fontSize = 12.sp,
                            color = Color.White,
                        )
                    }
                }
            }

            // Saran kalibrasi kompas (sama seperti Google Maps).
            if (sumberArah == SumberArah.KOMPAS && kompasAkurasi <= ArahKompas.RENDAH) {
                Surface(
                    shape = RoundedCornerShape(9999.dp),
                    color = Color(0xFFFFF3E0).copy(alpha = 0.95f),
                ) {
                    Text(
                        text = "Kompas kurang akurat — gerakkan HP membentuk angka 8",
                        fontSize = 11.sp,
                        color = Color(0xFF7A4F01),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // ------------------------------------------------- tombol kiri
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TombolBulatNav(
                ikon = Icons.Default.Add,
                deskripsi = "Zoom in",
                onClick = { zoom = (zoom + 0.5).coerceAtMost(20.0) },
            )
            TombolBulatNav(
                ikon = Icons.Default.Remove,
                deskripsi = "Zoom out",
                onClick = { zoom = (zoom - 0.5).coerceAtLeast(15.0) },
            )
        }

        // ------------------------------------------------ tombol kanan
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Kompas: menunjuk utara sebenarnya. Menekan = kembali heading-up.
            TombolBulatNav(
                deskripsi = if (hadapAtas) "Ubah ke utara di atas" else "Ikuti arah perjalanan",
                latar = if (hadapAtas) Color.White.copy(alpha = 0.95f) else CoralUtama,
                onClick = {
                    hadapAtas = !hadapAtas
                    ikut = true
                },
            ) {
                Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = null,
                    tint = if (hadapAtas) OnSurfaceVariant else Color.White,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (hadapAtas) -heading else 0f),
                )
            }

            // Suara navigasi on/off.
            TombolBulatNav(
                ikon = if (suaraAktif) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                deskripsi = if (suaraAktif) "Matikan suara" else "Nyalakan suara",
                tint = if (suaraAktif) Color.White else OnSurfaceVariant,
                latar = if (suaraAktif) CoralUtama else Color.White.copy(alpha = 0.95f),
                onClick = onToggleSuara,
            )

            // Lihat seluruh rute (zoom out ke seluruh jalur).
            TombolBulatNav(
                ikon = Icons.Default.Explore,
                deskripsi = "Lihat seluruh rute",
                onClick = {
                    ikut = false
                    miring = false
                    if (titikRute.size >= 2) {
                        peta?.zoomToBoundingBox(
                            org.osmdroid.util.BoundingBox.fromGeoPoints(titikRute),
                            true,
                            80,
                        )
                    }
                },
            )

            // Kembali ke POV navigasi.
            TombolBulatNav(
                ikon = Icons.Default.Navigation,
                deskripsi = "Pusatkan ke posisi saya",
                tint = if (ikut) Color.White else OnSurfaceVariant,
                latar = if (ikut) CoralUtama else Color.White.copy(alpha = 0.95f),
                onClick = {
                    ikut = true
                    miring = true
                    hadapAtas = true
                    zoom = 18.0
                },
            )
        }

        // -------------------------------------------------- panel bawah
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.97f),
            shadowElevation = 16.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatDurasiNavigasi(kemajuan?.sisaDetik ?: 0.0),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                            color = HijauEta,
                            maxLines = 1,
                        )
                        Text(
                            text = formatJarakNavigasi(kemajuan?.jarakSisaMeter ?: 0.0),
                            fontSize = 14.sp,
                            color = OnSurfaceVariant,
                            maxLines = 1,
                        )
                        if (kecepatan > 0.6) {
                            Surface(
                                shape = RoundedCornerShape(9999.dp),
                                color = Color(0xFFE8F5EE),
                            ) {
                                Text(
                                    text = formatKecepatan(kecepatan),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HijauEta,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Tiba pukul ${formatJamTiba(kemajuan?.sisaDetik ?: 0.0)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = HijauEta,
                        maxLines = 1,
                    )
                    Text(
                        text = resto?.name ?: "Tujuan",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    onClick = onAkhiri,
                    shape = RoundedCornerShape(9999.dp),
                    color = MerahAkhiriBg,
                    modifier = Modifier.height(46.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Akhiri navigasi",
                            tint = MerahAkhiri,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Akhiri",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MerahAkhiri,
                        )
                    }
                }
            }
        }
    }
}

// =====================================================================
// PETA NAVIGASI
// =====================================================================

/**
 * Peta penuh layar untuk FASE 2.
 *
 * MapView sengaja TIDAK menerima sentuhan (`setMultiTouchControls(false)`):
 * zoom & geser diurus lapisan Compose di atasnya, karena peta ini sedang
 * dimiringkan 3D sehingga koordinat sentuhan mentah tidak lagi cocok
 * dengan koordinat peta.
 */
@Composable
private fun PetaNav(
    modifier: Modifier = Modifier,
    titikRute: List<GeoPoint>,
    titikDilalui: List<GeoPoint>,
    titikTersisa: List<GeoPoint>,
    latUser: Double,
    lngUser: Double,
    heading: Float,
    ikut: Boolean,
    hadapAtas: Boolean,
    zoom: Double,
    latResto: Double?,
    lngResto: Double?,
    namaResto: String?,
    titikBelokan: GeoPoint?,
    onPetaSiap: (MapView) -> Unit,
) {
    val context = LocalContext.current
    var petaRef by remember { mutableStateOf<MapView?>(null) }

    // Gambar titik & garis dibuat sekali, bukan tiap update GPS. Sebelumnya
    // bitmap panah dibuat ulang setiap detik — pemborosan memori + GC.
    val ikonTujuan = remember(context) { lingkaranNav(context, "#AE3115", 10f) }
    val ikonBelokan = remember(context) { lingkaranNav(context, "#FF6B4A", 6f) }

    DisposableEffect(petaRef) {
        val peta = petaRef
        onDispose { peta?.let { runCatching { it.onPause() } } }
    }

    Box(modifier = modifier.clipToBounds().background(AbuPeta)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                Configuration.getInstance().userAgentValue = "YUMI-UAS/1.0 (student project)"
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    // Sentuhan diurus lapisan Compose (lihat PetaNav).
                    setMultiTouchControls(false)
                    setBuiltInZoomControls(false)
                    controller.setZoom(zoom)
                    controller.setCenter(
                        if (latUser != 0.0) GeoPoint(latUser, lngUser)
                        else GeoPoint(-6.2562, 106.6186)
                    )
                    petaRef = this
                    onPetaSiap(this)
                }
            },
            update = { },
        )

        // Overlay & kamera di fase composition (bukan di update block) —
        // memanggil invalidate() di update block memicu loop layout tanpa
        // henti yang membuat aplikasi "not responding".
        LaunchedEffect(
            petaRef, titikRute, titikDilalui, titikTersisa,
            latResto, lngResto, titikBelokan,
        ) {
            val peta = petaRef ?: return@LaunchedEffect
            peta.overlays.clear()

            // 1) Casing putih untuk seluruh rute.
            if (titikRute.size >= 2) {
                peta.overlays.add(Polyline().apply {
                    setPoints(titikRute)
                    outlinePaint.color = android.graphics.Color.WHITE
                    outlinePaint.strokeWidth = 26f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                })
            }

            // 2) Bagian yang SUDAH dilalui: abu-abu (seperti GMaps).
            if (titikDilalui.size >= 2) {
                peta.overlays.add(Polyline().apply {
                    setPoints(titikDilalui)
                    outlinePaint.color = android.graphics.Color.parseColor("#9E9E9E")
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                })
            }

            // 3) Bagian yang MASIH ditempuh: coral.
            if (titikTersisa.size >= 2) {
                peta.overlays.add(Polyline().apply {
                    setPoints(titikTersisa)
                    outlinePaint.color = android.graphics.Color.parseColor("#FF6B4A")
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                })
            }

            // 4) Titik belokan berikutnya — supaya user tahu persis di mana
            //    harus berbelok, bukan cuma dari angka.
            titikBelokan?.let { titik ->
                peta.overlays.add(Marker(peta).apply {
                    position = titik
                    icon = ikonBelokan
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                })
            }

            // 5) Tujuan.
            if (latResto != null && lngResto != null) {
                peta.overlays.add(Marker(peta).apply {
                    position = GeoPoint(latResto, lngResto)
                    title = namaResto ?: "Tujuan"
                    icon = ikonTujuan
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                })
            }

            peta.invalidate()
        }

        // Kamera dipisah dari penggambaran overlay: arah hadap berubah sampai
        // ~10 kali per detik dari sensor, sedangkan overlay hanya berubah
        // sekali per update GPS. Kalau digabung, polyline & marker dibuat
        // ulang 10 kali per detik — boros memori dan bikin peta tersendat.
        var orientasiTerakhir by remember { mutableStateOf(0f) }
        LaunchedEffect(petaRef, latUser, lngUser, heading, ikut, hadapAtas, zoom) {
            val peta = petaRef ?: return@LaunchedEffect
            if (!ikut || latUser == 0.0) return@LaunchedEffect

            // Pusat kamera digeser ke DEPAN user searah perjalanan, jadi user
            // selalu tampil di PUCK_FRAKSI layar dan jalan yang akan dilewati
            // terlihat lebih banyak (POV navigasi).
            val tinggi = peta.height.toFloat().takeIf { it > 0f } ?: 1920f
            val geser = (PUCK_FRAKSI - 0.5f) * tinggi * meterPerPiksel(latUser, zoom)
            val arahLayar = if (hadapAtas) heading else 0f
            peta.controller.setZoom(zoom)
            peta.controller.setCenter(titikDepan(latUser, lngUser, arahLayar, geser.toDouble()))

            // Rotasi hanya diperbarui kalau berubah > 1°, supaya tidak
            // memicu requestLayout puluhan kali per detik.
            val target = if (hadapAtas) -heading else 0f
            if (Math.abs(ArahHadap.selisih(orientasiTerakhir, target)) > 1f) {
                peta.setMapOrientation(target)
                orientasiTerakhir = target
            }
            peta.invalidate()
        }
    }
}

/** Tombol bulat khas HUD navigasi. */
@Composable
private fun TombolBulatNav(
    ikon: ImageVector? = null,
    deskripsi: String,
    tint: Color = OnSurfaceVariant,
    latar: Color = Color.White.copy(alpha = 0.95f),
    onClick: () -> Unit,
    isi: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = latar,
        shadowElevation = 6.dp,
        modifier = Modifier.size(46.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isi != null) {
                isi()
            } else if (ikon != null) {
                Icon(
                    imageVector = ikon,
                    contentDescription = deskripsi,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/**
 * Panah posisi user (navigation puck).
 *
 * Digambar langsung di Compose supaya selalu tajam dan posisinya pasti di
 * titik putar kemiringan 3D. [rotasi] dipakai saat peta mode utara-di-atas:
 * panah ikut berputar mengikuti arah hadap.
 */
@Composable
private fun PanahUser(
    modifier: Modifier = Modifier,
    fraksi: Float,
    rotasi: Float,
    akurasi: Float,
) {
    CanvasCompose(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * fraksi
        val pusat = Offset(cx, cy)

        // Lingkaran akurasi GPS (kalau ada) — seperti "aura" di GMaps.
        if (akurasi > 0f) {
            drawCircle(
                color = Color(0x223B82F6),
                radius = akurasi,
                center = pusat,
            )
        }

        // Cincin cahaya di belakang panah.
        drawCircle(color = Color(0x33FF6B4A), radius = 30.dp.toPx(), center = pusat)
        drawCircle(color = Color(0x1F3B82F6), radius = 22.dp.toPx(), center = pusat)

        // Cakram putih + garis tepi coral.
        drawCircle(color = Color.White, radius = 15.dp.toPx(), center = pusat)
        drawCircle(
            color = CoralUtama,
            radius = 15.dp.toPx(),
            center = pusat,
            style = Stroke(width = 2.5.dp.toPx()),
        )

        // Panah menghadap ke atas layar (arah perjalanan). Titik-titiknya
        // dihitung sendiri (bukan pakai rotate()) supaya tidak bergantung
        // pada API gambar Compose dan tetap tajam di semua densitas.
        val ujung = 11.dp.toPx()
        val lebar = 7.dp.toPx()
        val rad = Math.toRadians(rotasi.toDouble())
        val kos = cos(rad).toFloat()
        val sin = sin(rad).toFloat()

        /** Titik relatif terhadap pusat, sudah diputar sebesar [rotasi]. */
        fun titik(dx: Float, dy: Float): Offset =
            Offset(cx + dx * kos - dy * sin, cy + dx * sin + dy * kos)

        val path = Path().apply {
            val atas = titik(0f, -ujung)
            val kiri = titik(-lebar, ujung * 0.7f)
            val tengah = titik(0f, ujung * 0.2f)
            val kanan = titik(lebar, ujung * 0.7f)
            moveTo(atas.x, atas.y)
            lineTo(kiri.x, kiri.y)
            lineTo(tengah.x, tengah.y)
            lineTo(kanan.x, kanan.y)
            close()
        }
        drawPath(path, CoralUtama)
    }
}

// =====================================================================
// Alat bantu
// =====================================================================

/** Jaga layar tetap menyala selama HUD navigasi tampil. */
@Composable
private fun TetapHidup() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = context.cariActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
}

/** Cari Activity dari Context (dipakai untuk flag window). */
private fun Context.cariActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Skala peta: berapa meter yang diwakili satu piksel pada [zoom] tertentu.
 * Dipakai untuk menggeser kamera sejauh pecahan layar tertentu.
 */
private fun meterPerPiksel(lat: Double, zoom: Double): Double =
    156_543.03392 * cos(Math.toRadians(lat)) / 2.0.pow(zoom)

/** Titik [meter] di depan posisi user searah [bearing]. */
private fun titikDepan(lat: Double, lng: Double, bearing: Float, meter: Double): GeoPoint {
    val rad = Math.toRadians(bearing.toDouble())
    val dLat = (meter / 111_132.0) * cos(rad)
    val penyebut = 111_320.0 * cos(Math.toRadians(lat))
    val dLng = if (penyebut != 0.0) (meter / penyebut) * sin(rad) else 0.0
    return GeoPoint(lat + dLat, lng + dLng)
}

/** Label moda di HUD: "Pejalan Kaki" / "Motor" / "Mobil". */
private fun labelMode(mode: TransportMode): String = when (mode) {
    TransportMode.WALK -> "Pejalan Kaki"
    TransportMode.MOTOR -> "Motor"
    TransportMode.CAR -> "Mobil"
}

/** Logo tiap moda. */
private fun ikonMode(mode: TransportMode): ImageVector = when (mode) {
    TransportMode.WALK -> Icons.Default.DirectionsWalk
    TransportMode.MOTOR -> Icons.Default.TwoWheeler
    TransportMode.CAR -> Icons.Default.DirectionsCar
}

/** Titik bulat berwarna untuk marker peta. */
private fun lingkaranNav(context: Context, warna: String, radiusDp: Float): Drawable {
    val kerapatan = context.resources.displayMetrics.density
    val radius = radiusDp * kerapatan
    val ukuran = (radius * 2 + 6 * kerapatan).toInt()
    val bitmap = Bitmap.createBitmap(ukuran, ukuran, Bitmap.Config.ARGB_8888)
    val kanvas = Canvas(bitmap)
    val kuas = Paint(Paint.ANTI_ALIAS_FLAG)
    val tengah = ukuran / 2f

    kuas.color = android.graphics.Color.parseColor(warna)
    kanvas.drawCircle(tengah, tengah, radius, kuas)

    kuas.style = Paint.Style.STROKE
    kuas.strokeWidth = 2.5f * kerapatan
    kuas.color = android.graphics.Color.WHITE
    kanvas.drawCircle(tengah, tengah, radius, kuas)

    return BitmapDrawable(context.resources, bitmap)
}
