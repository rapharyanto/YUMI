package org.umn.yumi.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.RoundaboutRight
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.TurnSharpLeft
import androidx.compose.material.icons.filled.TurnSharpRight
import androidx.compose.material.icons.filled.TurnSlightLeft
import androidx.compose.material.icons.filled.TurnSlightRight
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.repository.Arahan
import org.umn.yumi.data.repository.JenisManuver
import org.umn.yumi.data.repository.SuaraNavigasi
import org.umn.yumi.data.repository.formatJarakUcapan
import org.umn.yumi.ui.viewmodel.MapLocationViewModel

// ---------------------------------------------------------------- palet warna
private val PrimaryColor = Color(0xFFAE3115)
private val PrimaryContainer = Color(0xFFFFDAD2)
private val SecondaryColor = Color(0xFF006C49)
private val SecondaryContainer = Color(0xFF6CF8BB)
private val OnSecondaryContainer = Color(0xFF00714D)
private val SurfaceBackground = Color(0xFFFDF8FF)
private val SurfaceContainerLow = Color(0xFFF7F1FF)
private val SurfaceContainerHigh = Color(0xFFEBE5F9)
private val OnSurfaceVariant = Color(0xFF59413C)
private val OnSurfaceText = Color(0xFF1C1A28)
private val TertiaryContainer = Color(0xFFD78900)

// Palet khusus FASE 2 (layar navigasi) — diambil langsung dari CSS desain.
private val CoralUtama = Color(0xFFFF6B4A) // kartu instruksi
private val CoralTua = Color(0xFFAE3115) // strip mode
private val HijauEta = Color(0xFF006C49) // angka ETA
private val MerahAkhiri = Color(0xFF93000A) // teks tombol Akhiri
private val MerahAkhiriBg = Color(0xFFFFDAD6) // latar tombol Akhiri
private val AbuPeta = Color(0xFFEDE7DF) // latar peta / fallback tile

// Pengaturan POV 3D layar navigasi (FASE 2). Ubah angka di sini kalau mau
// peta lebih/kurang miring — tidak perlu sentuh kode lain.
private const val POV_MIRING = 40f // derajat kemiringan peta
private const val POV_JARAK_KAMERA = 2.2f // kelipatan tinggi layar (makin besar = makin landai)
private const val POV_SKALA_X = 1.40f // pelebaran supaya tetap penuh
private const val POV_SKALA_Y = 2.40f // pemanjangan ke atas (dikoreksi perspektif)
private const val POV_PIVOT_Y = 0.80f // titik putar: dekat posisi user
private const val POV_OFFSET_METER = 420.0 // pusat kamera digeser ke depan (m)

/**
 * Halaman Peta / rute.
 *
 * Dibuka dari Detail Resto lewat tombol "Buka Rute", membawa [restoId] resto
 * yang dipilih — jadi rute selalu mengarah ke resto itu, bukan resto contoh.
 */
@Composable
fun MapLocationScreen(
    restoId: Int,
    onNavigateBack: () -> Unit = {},
    viewModel: MapLocationViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val posisi = rememberPosisiUser()
    val suara = remember { SuaraNavigasi(context) }

    var peta by remember { mutableStateOf<MapView?>(null) }
    var sudahFit by remember { mutableStateOf(false) }

    LaunchedEffect(restoId) { viewModel.muat(restoId) }

    // Posisi GPS -> ViewModel (memicu hitung rute + nama kecamatan).
    LaunchedEffect(posisi.lat, posisi.lng, posisi.dariGps) {
        if (posisi.dariGps || viewModel.latUser == 0.0) {
            viewModel.perbaruiPosisi(
                lat = posisi.lat,
                lng = posisi.lng,
                dariGpsBaru = posisi.dariGps,
                arahGps = posisi.arah,
                kecepatanMps = posisi.kecepatan,
                akurasiMeter = posisi.akurasi,
            )
        }
    }

    // Rute baru -> peta perlu di-fit ulang.
    LaunchedEffect(viewModel.rute) { sudahFit = false }

    // Sensor arah (rotasi+giroskop) hanya didaftarkan selama navigasi
    // berjalan — hemat baterai, dan di FASE 1 memang tidak dipakai.
    val kompas = rememberArahKompas(aktif = viewModel.navigasiAktif)
    LaunchedEffect(kompas.derajat, kompas.akurasi) {
        viewModel.perbaruiKompas(kompas.derajat, kompas.akurasi)
    }

    // Selama navigasi aktif posisi diikuti lebih rapat (1 detik) supaya panah
    // dan angka jarak bergerak mulus seperti aplikasi navigasi sungguhan.
    LacakPosisiUser(
        aktif = viewModel.navigasiAktif,
        intervalMs = 1_000L,
    ) { p ->
        viewModel.perbaruiPosisi(
            lat = p.lat,
            lng = p.lng,
            dariGpsBaru = true,
            arahGps = p.arah,
            kecepatanMps = p.kecepatan,
            akurasiMeter = p.akurasi,
        )
    }

    // Suara: ViewModel sudah memutuskan kalimat mana yang layak diucapkan
    // (ambang 600 m / 250 m / 100 m / "sekarang"), jadi layar tinggal memutar.
    LaunchedEffect(viewModel.suaraPemicu) {
        if (viewModel.suaraPemicu == 0) return@LaunchedEffect
        if (!viewModel.suaraAktif) return@LaunchedEffect
        val kalimat = viewModel.suaraTeks ?: return@LaunchedEffect
        suara.ucapkan(kalimat, ulangi = true)
    }

    DisposableEffect(Unit) {
        onDispose { suara.lepas() }
    }

    val aturSuara: (Boolean) -> Unit = { aktif ->
        viewModel.aturSuara(aktif)
        Toast.makeText(
            context,
            if (aktif) "Suara GPS Diaktifkan!" else "Suara GPS Dimatikan",
            Toast.LENGTH_SHORT,
        ).show()
        if (aktif) {
            // Saat navigasi berjalan, yang diulang adalah instruksi yang
            // SEDANG berlaku — bukan belokan pertama rute.
            val kalimat = viewModel.instruksiSekarang()
            scope.launch {
                if (kalimat != null) suara.ucapkan(kalimat, ulangi = true)
            }
        } else {
            suara.hentikan()
        }
    }

    val resto = viewModel.resto

    Surface(color = SurfaceBackground, modifier = Modifier.fillMaxSize()) {
        // FASE 2: begitu tombol "Mulai Navigasi" ditekan, halaman langsung
        // berganti ke HUD navigasi penuh (peta + kartu instruksi + panel ETA).
        if (viewModel.navigasiAktif) {
            NavigasiHud(
                resto = resto,
                mode = viewModel.mode,
                kemajuan = viewModel.kemajuan,
                belokan = viewModel.belokan,
                titikRute = viewModel.rute?.titik.orEmpty(),
                titikDilalui = viewModel.titikDilalui,
                titikTersisa = viewModel.titikTersisa,
                latUser = viewModel.latUser,
                lngUser = viewModel.lngUser,
                heading = viewModel.heading,
                sumberArah = viewModel.sumberArah,
                kompasAkurasi = viewModel.kompasAkurasi,
                kecepatan = viewModel.kecepatan,
                akurasiGps = viewModel.akurasiGps,
                suaraAktif = viewModel.suaraAktif,
                sedangRuteUlang = viewModel.sedangRuteUlang,
                onToggleSuara = { aturSuara(!viewModel.suaraAktif) },
                onAkhiri = {
                    // 1) Pindah ke FASE 1 dulu — UI langsung merespons.
                    viewModel.hentikanNavigasi()
                    // 2) Audio dimatikan setelah layar berganti supaya tidak
                    //    ada pekerjaan berat di dalam onClick.
                    scope.launch {
                        withFrameNanos { }
                        runCatching { suara.hentikan() }
                    }
                },
            )
        } else {
        Column(modifier = Modifier.fillMaxSize()) {
            HeaderRute(lokasi = viewModel.labelLokasi, onBack = onNavigateBack)

            // Peta dipisah dari area scroll. Cubit dua jari di atas peta hanya
            // meng-zoom peta — halaman tidak ikut tergeser dan zoom tidak
            // tersendat. Scroll (satu jari) tetap jalan di daftar kartu bawah.
            PetaRute(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                titikRute = viewModel.rute?.titik.orEmpty(),
                latUser = viewModel.latUser,
                lngUser = viewModel.lngUser,
                latResto = resto?.lat,
                lngResto = resto?.lng,
                namaResto = resto?.name,
                namaJalanBerikut = viewModel.arahanSekarang?.namaJalan,
                sudahFit = sudahFit,
                onPetaSiap = { peta = it },
                onSudahFit = { sudahFit = true },
                onPusatkan = {
                    peta?.controller?.animateTo(GeoPoint(viewModel.latUser, viewModel.lngUser))
                },
                onLihatRute = {
                    val titik = viewModel.rute?.titik.orEmpty()
                    if (titik.size >= 2) {
                        peta?.zoomToBoundingBox(BoundingBox.fromGeoPoints(titik), true, 90)
                    }
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // Scroll hanya untuk SATU jari. Gerakan dua jari (cubit
                    // untuk zoom peta) tidak ikut menggeser halaman.
                    .scrollSatuJari()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KartuTujuan(
                    namaResto = resto?.name ?: "Memuat restoran…",
                    memuat = viewModel.memuatResto || viewModel.memuatRute,
                    ringkasanEta = viewModel.ringkasanEta(),
                    mode = viewModel.mode,
                    etaJalanKaki = viewModel.etaRingkas(TransportMode.WALK),
                    etaMotor = viewModel.etaRingkas(TransportMode.MOTOR),
                    etaMobil = viewModel.etaRingkas(TransportMode.CAR),
                    suaraAktif = viewModel.suaraAktif,
                    navigasiAktif = viewModel.navigasiAktif,
                    onToggleSuara = { aturSuara(!viewModel.suaraAktif) },
                    onPilihMode = viewModel::pilihMode,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    viewModel.galatRute?.let {
                        Text(it, fontSize = 11.sp, color = PrimaryColor)
                    }

                    KartuManuver(
                        arahan = viewModel.arahanSekarang,
                        jarakMeter = viewModel.jarakKeArahan,
                        suaraAktif = viewModel.suaraAktif,
                    )

                    KartuResto(
                        resto = resto,
                        ringkasanJalan = viewModel.ringkasanJalan,
                        navigasiAktif = viewModel.navigasiAktif,
                        onMulaiNavigasi = {
                            // Status suara TIDAK diubah di sini: menekan "Mulai
                            // Navigasi" tidak boleh memunculkan notifikasi suara
                            // aktif/mati. Pengucapan arahan ditangani LaunchedEffect
                            // lewat pemicuUlang, jadi tidak dobel.
                            viewModel.mulaiNavigasi()
                        },
                        onHentikanNavigasi = {
                            viewModel.hentikanNavigasi()
                            suara.hentikan()
                        },
                        onTiba = { viewModel.tandaiTiba() },
                    )
                }
            }
        }
        }

        if (viewModel.tiba) {
            ModalTiba(
                namaResto = resto?.name ?: "restoran ini",
                onDismiss = { viewModel.tutupModalTiba() },
            )
        }
    }
}

// =====================================================================
// FASE 2 — layar navigasi penuh (HUD)
// =====================================================================

// ------------------------------------------------------------------- header
@Composable
private fun HeaderRute(lokasi: String, onBack: () -> Unit) {
    Surface(
        color = SurfaceBackground,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = OnSurfaceText)
            }

            // Chip lokasi: nama kecamatan posisi user saat ini (reverse geocoding OSM).
            Surface(shape = CircleShape, color = SurfaceContainerHigh) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = PrimaryColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = lokasi,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------- kartu tujuan + mode
@Composable
private fun KartuTujuan(
    namaResto: String,
    memuat: Boolean,
    ringkasanEta: String,
    mode: TransportMode,
    etaJalanKaki: String,
    etaMotor: String,
    etaMobil: String,
    suaraAktif: Boolean,
    navigasiAktif: Boolean,
    onToggleSuara: () -> Unit,
    onPilihMode: (TransportMode) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            // zIndex memastikan kartu ini tetap di depan peta OSM saat peta
            // digambar ulang (zoom / mulai navigasi).
            .zIndex(1f)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(PrimaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Navigation,
                            contentDescription = null,
                            tint = PrimaryColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(SecondaryColor, CircleShape)
                            )
                            Text(
                                text = if (navigasiAktif) "NAVIGASI AKTIF" else "RUTE AKTIF TERPILIH",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondaryColor,
                            )
                        }
                        Text(
                            text = namaResto,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSurfaceText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onToggleSuara,
                    modifier = Modifier
                        .size(36.dp)
                        .background(SurfaceContainerLow, CircleShape),
                ) {
                    Icon(
                        imageVector = if (suaraAktif) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = if (suaraAktif) "Matikan suara GPS" else "Nyalakan suara GPS",
                        tint = if (suaraAktif) PrimaryColor else OnSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceContainerLow, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (memuat) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = PrimaryColor,
                        )
                    } else {
                        Icon(
                            Icons.Default.Straighten,
                            contentDescription = null,
                            tint = PrimaryColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = ringkasanEta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSurfaceText,
                    )
                }

                Surface(color = SecondaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            Icons.Default.Bolt,
                            contentDescription = null,
                            tint = OnSecondaryContainer,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            if (navigasiAktif) "Live" else "Estimasi",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSecondaryContainer,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceContainerHigh.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TombolMode(
                    judul = "Pejalan Kaki",
                    waktu = etaJalanKaki,
                    ikon = Icons.Default.DirectionsWalk,
                    terpilih = mode == TransportMode.WALK,
                    modifier = Modifier.weight(1f),
                    onClick = { onPilihMode(TransportMode.WALK) },
                )
                TombolMode(
                    judul = "Motor",
                    waktu = etaMotor,
                    ikon = Icons.Default.TwoWheeler,
                    terpilih = mode == TransportMode.MOTOR,
                    modifier = Modifier.weight(1f),
                    onClick = { onPilihMode(TransportMode.MOTOR) },
                )
                TombolMode(
                    judul = "Mobil",
                    waktu = etaMobil,
                    ikon = Icons.Default.DirectionsCar,
                    terpilih = mode == TransportMode.CAR,
                    modifier = Modifier.weight(1f),
                    onClick = { onPilihMode(TransportMode.CAR) },
                )
            }
        }
    }
}

@Composable
private fun TombolMode(
    judul: String,
    waktu: String,
    ikon: ImageVector,
    terpilih: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (terpilih) Color.White else Color.Transparent,
        shadowElevation = if (terpilih) 2.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = ikon,
                    contentDescription = null,
                    tint = if (terpilih) PrimaryColor else OnSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = judul,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (terpilih) PrimaryColor else OnSurfaceVariant,
                )
            }
            Text(
                text = waktu,
                fontSize = 10.sp,
                color = if (terpilih) PrimaryColor else OnSurfaceVariant.copy(alpha = 0.8f),
            )
        }
    }
}

// ---------------------------------------------------------------------- peta
@Composable
private fun PetaRute(
    modifier: Modifier = Modifier,
    titikRute: List<GeoPoint>,
    latUser: Double,
    lngUser: Double,
    latResto: Double?,
    lngResto: Double?,
    namaResto: String?,
    namaJalanBerikut: String?,
    sudahFit: Boolean,
    onPetaSiap: (MapView) -> Unit,
    onSudahFit: () -> Unit,
    onPusatkan: () -> Unit,
    onLihatRute: () -> Unit,
) {
    val context = LocalContext.current
    var petaLokal by remember { mutableStateOf<MapView?>(null) }

    // Saat layar ini ditutup, peta cukup di-pause (berhenti menggambar &
    // memuat tile). onDetach() sengaja TIDAK dipakai: setelah onDetach()
    // MapView tidak boleh dipakai lagi dan repository-nya null, sehingga
    // update yang telat jalan bikin crash NullPointerException.
    DisposableEffect(petaLokal) {
        val peta = petaLokal
        onDispose {
            peta?.let { p -> runCatching { p.onPause() } }
        }
    }

    // clipToBounds WAJIB di sini: MapView osmdroid menggambar ulang di luar
    // batasnya saat di-zoom / invalidate. Tanpa ini, peta menimpa kartu mode
    // (Jalan Kaki / Motor / Mobil) yang ada di atasnya.
    Box(modifier = modifier.clipToBounds().background(SurfaceContainerLow)) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            factory = { ctx ->
                Configuration.getInstance().userAgentValue = "YUMI-UAS/1.0 (student project)"
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    // Tidak ada tombol +/− sama sekali: zoom cukup dengan cubit
                    // dua jari (pinch) seperti Google Maps.
                    setBuiltInZoomControls(false)
                    controller.setZoom(15.5)
                    controller.setCenter(
                        if (latUser != 0.0) GeoPoint(latUser, lngUser)
                        else GeoPoint(-6.2562, 106.6186)
                    )
                    petaLokal = this
                    onPetaSiap(this)
                }
            },
            // Sengaja kosong: semua penggambaran overlay dipindah ke
            // LaunchedEffect di bawah (lihat alasannya di komentar sana).
            update = { },
        )

        // Overlay & kamera diurus di fase composition, BUKAN di update block.
        //
        // update block dijalankan Compose saat fase LAYOUT. Kalau di dalamnya
        // kita memanggil overlays.clear() + Marker() + invalidate(), MapView
        // minta layout ulang → update block jalan lagi → berulang tanpa
        // henti. Itulah penyebab "YUMI is not responding" (main thread 100%).
        LaunchedEffect(petaLokal, titikRute, latUser, lngUser, latResto, lngResto, sudahFit) {
            val peta = petaLokal ?: return@LaunchedEffect
            peta.overlays.clear()

            // 1) Garis rute: casing putih + garis merah di atasnya,
            //    supaya terbaca jelas di atas peta OSM.
            if (titikRute.size >= 2) {
                peta.overlays.add(Polyline().apply {
                    setPoints(titikRute)
                    outlinePaint.color = android.graphics.Color.WHITE
                    outlinePaint.strokeWidth = 20f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                })
                peta.overlays.add(Polyline().apply {
                    setPoints(titikRute)
                    outlinePaint.color = android.graphics.Color.parseColor("#AE3115")
                    outlinePaint.strokeWidth = 11f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                })
            }

            // 2) Titik user
            if (latUser != 0.0) {
                peta.overlays.add(Marker(peta).apply {
                    position = GeoPoint(latUser, lngUser)
                    title = "Posisi kamu"
                    icon = titikUser(context)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                })
            }

            // 3) Titik resto tujuan
            if (latResto != null && lngResto != null) {
                peta.overlays.add(Marker(peta).apply {
                    position = GeoPoint(latResto, lngResto)
                    title = namaResto ?: "Tujuan"
                    snippet = "Tujuan rute"
                    icon = titikTujuan(context)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                })
            }

            // 4) Fit kamera sekali per rute
            if (!sudahFit && titikRute.size >= 2) {
                peta.zoomToBoundingBox(BoundingBox.fromGeoPoints(titikRute), true, 90)
                onSudahFit()
            }

            peta.invalidate()
        }

        // Label jalan yang sedang dilewati
        namaJalanBerikut?.takeIf { it.isNotBlank() }?.let { jalan ->
            Surface(
                color = Color.White.copy(alpha = 0.95f),
                shape = RoundedCornerShape(6.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Default.TurnSlightRight,
                        contentDescription = null,
                        tint = PrimaryColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        "Lewat $jalan",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Tombol kompas & pusatkan lokasi
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onLihatRute,
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Explore,
                        contentDescription = "Lihat seluruh rute",
                        tint = PrimaryColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Surface(
                onClick = onPusatkan,
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 3.dp,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = "Pusatkan ke lokasi saya",
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** Titik biru-hijau bertanda posisi user. */
private fun titikUser(context: Context): Drawable = lingkaran(context, "#006C49", 9f)

/** Titik merah bertanda resto tujuan. */
private fun titikTujuan(context: Context): Drawable = lingkaran(context, "#AE3115", 10f)

/**
 * Membuat area scroll hanya menerima geseran SATU jari.
 *
 * Tanpa ini, cubit dua jari di atas peta ikut terbaca sebagai geseran halaman
 * sehingga zoom peta jadi tersendat. Semua event dengan 2+ jari dimatikan
 * sebelum sempat dipakai oleh [androidx.compose.foundation.verticalScroll].
 */
private fun Modifier.scrollSatuJari(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.size > 1) {
                event.changes.forEach { it.consume() }
            }
        }
    }
}

private fun lingkaran(context: Context, warna: String, radiusDp: Float): Drawable {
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

// ------------------------------------------------------------ kartu manuver
@Composable
private fun KartuManuver(
    arahan: org.umn.yumi.data.repository.Arahan?,
    jarakMeter: Double,
    suaraAktif: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PrimaryColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(Color.White, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ikonManuver(arahan?.jenis),
                        contentDescription = null,
                        tint = PrimaryColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column {
                    Text(
                        "LANGKAH SELANJUTNYA",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    Text(
                        text = teksManuver(arahan?.jenis, arahan?.namaJalan),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (jarakMeter > 0) "${formatJarakUcapan(jarakMeter)} lagi" else "Menghitung…",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (suaraAktif) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    contentDescription = null,
                    tint = Color(0xFFFFDDB8),
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = if (suaraAktif) "Suara ON" else "Mute",
                    fontSize = 9.sp,
                    color = Color(0xFFFFDDB8),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Ikon panah sesuai jenis belokan dari OSRM. */
internal fun ikonManuver(jenis: JenisManuver?): ImageVector = when (jenis) {
    JenisManuver.BELOK_KANAN -> Icons.Default.TurnRight
    JenisManuver.BELOK_KIRI -> Icons.Default.TurnLeft
    JenisManuver.AGAK_KANAN -> Icons.Default.TurnSlightRight
    JenisManuver.AGAK_KIRI -> Icons.Default.TurnSlightLeft
    JenisManuver.TAJAM_KANAN -> Icons.Default.TurnSharpRight
    JenisManuver.TAJAM_KIRI -> Icons.Default.TurnSharpLeft
    JenisManuver.PUTAR_BALIK -> Icons.Default.UTurnLeft
    JenisManuver.BUNDARAN -> Icons.Default.RoundaboutRight
    JenisManuver.TIBA -> Icons.Default.Flag
    JenisManuver.LURUS, JenisManuver.MULAI -> Icons.Default.Straight
    else -> Icons.Default.Navigation
}

/** Judul pendek untuk kartu manuver (tanpa angka jarak). */
internal fun teksManuver(jenis: JenisManuver?, namaJalan: String?): String {
    val ke = if (!namaJalan.isNullOrBlank()) " ke $namaJalan" else ""
    return when (jenis) {
        JenisManuver.BELOK_KANAN -> "Belok kanan$ke"
        JenisManuver.BELOK_KIRI -> "Belok kiri$ke"
        JenisManuver.AGAK_KANAN -> "Agak ke kanan$ke"
        JenisManuver.AGAK_KIRI -> "Agak ke kiri$ke"
        JenisManuver.TAJAM_KANAN -> "Tajam ke kanan$ke"
        JenisManuver.TAJAM_KIRI -> "Tajam ke kiri$ke"
        JenisManuver.PUTAR_BALIK -> "Putar balik$ke"
        JenisManuver.BUNDARAN -> "Masuk bundaran$ke"
        JenisManuver.TIBA -> "Sampai di tujuan"
        JenisManuver.LURUS, JenisManuver.MULAI -> "Lurus terus$ke"
        else -> "Lanjutkan perjalanan$ke"
    }
}

// --------------------------------------------------------------- kartu resto
@Composable
private fun KartuResto(
    resto: Restaurant?,
    ringkasanJalan: List<String>,
    navigasiAktif: Boolean,
    onMulaiNavigasi: () -> Unit,
    onHentikanNavigasi: () -> Unit,
    onTiba: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Default.Storefront,
                            contentDescription = null,
                            tint = TertiaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = resto?.name ?: "—",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSurfaceText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(color = SecondaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(SecondaryColor, CircleShape)
                        )
                        Text(
                            text = resto?.openingHours ?: "—",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnSecondaryContainer,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Alamat resto: satu baris penuh, digeser sedikit ke bawah dari nama
            // resto — jadi teksnya memanjang ke kanan, bukan turun jadi dua baris.
            Text(
                text = resto?.address ?: resto?.location ?: "Alamat belum tersedia",
                fontSize = 11.sp,
                color = OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            )

            // Ringkasan jalan: Jl. posisi user > Jl. berikutnya > nama resto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ringkasanJalan.take(3).forEachIndexed { i, nama ->
                    if (i > 0) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Surface(
                        color = if (i == 0) SurfaceContainerHigh else PrimaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = nama,
                            fontSize = 10.sp,
                            fontWeight = if (i == 0) FontWeight.SemiBold else FontWeight.Bold,
                            color = if (i == 0) OnSurfaceText else PrimaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Button(
                onClick = if (navigasiAktif) onHentikanNavigasi else onMulaiNavigasi,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (navigasiAktif) TertiaryContainer else PrimaryColor
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (navigasiAktif) "Hentikan Navigasi" else "Mulai Navigasi",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }

            // "Tiba di Lokasi": lebar penuh & tinggi sama seperti "Mulai
            // Navigasi", persis di bawahnya.
            Button(
                onClick = onTiba,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SecondaryContainer,
                    contentColor = OnSecondaryContainer,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tiba di Lokasi",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun ModalTiba(namaResto: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(SecondaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Celebration,
                        contentDescription = null,
                        tint = OnSecondaryContainer,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Text(
                    "Kamu Sudah Sampai!",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceText,
                )
                Text(
                    "Selamat menikmati di $namaResto. Jangan lupa bagikan pengalamanmu!",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    color = OnSurfaceVariant,
                )

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                ) {
                    Text("Tutup", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
