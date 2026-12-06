package org.umn.yumi.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import org.umn.yumi.data.model.JamBuka
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.fotoGedungModel
import org.umn.yumi.ui.viewmodel.VoiceAiViewModel
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Palet warna diambil langsung dari file desain Voice Assistant.
 * Disimpan lokal supaya layar ini tidak mengubah tema layar lain.
 */
private object V {
    val bg = Color(0xFFFDF8FF)
    val red = Color(0xFFAE3115)
    val orange = Color(0xFFFF6B4A)
    val green = Color(0xFF006C49)
    val ink = Color(0xFF1C1A28)
    val muted = Color(0xFF59413C)
    val deep = Color(0xFF3D0600)
    val lavender = Color(0xFFF1EBFF)
    val lavenderSoft = Color(0xFFF7F1FF)
    val pink = Color(0xFFFFDAD2)
    val lavenderChip = Color(0xFFEBE5F9)
    val gold = Color(0xFF855300)
    val garis = Color(0x66E1BFB8)
}

@Composable
fun VoiceAiScreen(
    onBukaPeta: () -> Unit = {},
    onKembali: () -> Unit = {},
    onBukaResto: (Int) -> Unit = {},
) {
    val vm: VoiceAiViewModel = viewModel()
    val posisi = rememberPosisiUser()
    val context = LocalContext.current

    LaunchedEffect(posisi.lat, posisi.lng, posisi.dariGps) {
        vm.perbaruiLokasi(posisi.lat, posisi.lng, posisi.dariGps)
    }

    var modeTeks by remember { mutableStateOf(false) }
    var mendengar by remember { mutableStateOf(false) }
    var sedangBicara by remember { mutableStateOf(false) }
    var teksManual by remember { mutableStateOf("") }
    var tersimpan by remember { mutableStateOf(setOf<Int>()) }

    // ---------- Text to Speech ----------
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { kode ->
            if (kode == TextToSpeech.SUCCESS) {
                engine?.language = Locale("id", "ID")
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { sedangBicara = false }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { sedangBicara = false }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        sedangBicara = false
                    }
                })
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose { tts?.stop(); tts?.shutdown() }
    }

    // ---------- Speech to Text ----------
    val recognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }
    DisposableEffect(Unit) {
        onDispose { recognizer.destroy() }
    }

    /**
     * Kirim pertanyaan ke Gemini, dan kalau ucapannya berupa permintaan
     * menuju resto tertentu ("gw mau ke resto X, arahin ya"), layar langsung
     * dibawa ke halaman detail resto itu.
     */
    fun kirimPertanyaan(teks: String) {
        vm.tanya(teks)
        vm.restoTujuan(teks)?.let { onBukaResto(it.id) }
    }

    fun mulaiDengar() {
        // JANGAN memanggil vm.ulangi() di sini: itu membuat Gemini langsung
        // menjawab pertanyaan sebelumnya begitu tombol Bicara ditekan,
        // padahal user belum mengucapkan apa pun.
        mendengar = true
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                mendengar = false
                val teks = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!teks.isNullOrBlank()) kirimPertanyaan(teks)
            }

            override fun onError(error: Int) {
                mendengar = false
            }

            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    fun kirimTeks(teks: String) {
        if (teks.isBlank()) return
        kirimPertanyaan(teks)
        teksManual = ""
    }

    val izinMic = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan -> if (diizinkan) mulaiDengar() }

    // Bacakan jawaban terbaru begitu Gemini selesai.
    val pesanAiTerakhir = vm.pesan.lastOrNull { !it.dariUser }
    LaunchedEffect(pesanAiTerakhir?.id) {
        val p = pesanAiTerakhir ?: return@LaunchedEffect
        if (p.galat) return@LaunchedEffect
        sedangBicara = true
        tts?.speak(p.teks, TextToSpeech.QUEUE_FLUSH, null, "yumi-ai")
    }

    val statusTeks = when {
        mendengar -> "MENDENGARKAN..."
        vm.memproses -> "MEMPROSES..."
        sedangBicara -> "BERBICARA..."
        vm.offline -> "MODE OFFLINE"
        else -> "SIAP MENDENGAR"
    }
    val judulGelombang = when {
        mendengar -> "Sedang mendengarkan suaramu..."
        vm.memproses -> "Mencari di ${vm.katalog.size} tempat..."
        sedangBicara -> "YUMI sedang menjawab"
        else -> "Tekan orb untuk mulai bicara"
    }
    val frekuensi = when {
        mendengar -> "Frekuensi suara aktif"
        vm.memproses -> "Mengirim pertanyaan ke Gemini"
        sedangBicara -> "Suara YUMI aktif"
        else -> "Menunggu suara"
    }
    val lokasiTeks = if (posisi.dariGps) {
        "GPS aktif " + String.format(Locale.US, "%.4f", posisi.lat) + ", " +
            String.format(Locale.US, "%.4f", posisi.lng)
    } else {
        "GPS belum aktif, memakai titik UMN"
    }

    val listState = rememberLazyListState()

    // Gulir ke pesan terbaru setiap ada pesan masuk.
    LaunchedEffect(vm.pesan.size) {
        if (vm.pesan.isNotEmpty()) {
            listState.animateScrollToItem(vm.pesan.size)
        }
    }

    // imePadding() mengangkat seluruh layar di atas keyboard, sehingga kolom
    // tulis pertanyaan tidak tertutup saat keyboard muncul.
    Column(
        Modifier
            .fillMaxSize()
            .background(V.bg)
            .imePadding()
    ) {
        HeaderVoice(
            statusTeks = statusTeks,
            modeTeks = modeTeks,
            onModeChange = { modeTeks = it },
            onKembali = onKembali,
            adaRiwayat = vm.pesan.isNotEmpty(),
            onBersihkan = { vm.bersihkan() },
        )

        // Riwayat percakapan: gelombang di atas, lalu seluruh pesan dari awal,
        // lalu carousel rekomendasi dari jawaban terakhir.
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "gelombang") {
                KartuGelombang(
                    judul = judulGelombang,
                    aktif = mendengar || sedangBicara,
                    frekuensi = frekuensi,
                )
            }

            items(vm.pesan, key = { it.id }) { p ->
                if (p.dariUser) {
                    GelembungUser(p.teks)
                } else {
                    val terakhir = p.id == pesanAiTerakhir?.id
                    GelembungAi(
                        judul = if (p.galat) "ADA KENDALA" else "JAWABAN YUMI",
                        isi = p.teks,
                        catatan = if (!p.galat && terakhir) {
                            "${vm.rekomendasi.size} tempat ditemukan di database"
                        } else {
                            null
                        },
                        memproses = false,
                        onUlangi = { vm.ulangi() },
                    )
                }
            }

            if (vm.memproses) {
                item(key = "memproses") {
                    GelembungAi(
                        judul = "JAWABAN YUMI",
                        isi = "",
                        catatan = null,
                        memproses = true,
                        onUlangi = {},
                    )
                }
            }

            item(key = "rekomendasi") {
                Spacer(Modifier.height(4.dp))
                BagianRekomendasi(
                    restos = vm.rekomendasi,
                    jarak = { vm.jarakKm(it) },
                    tersimpan = tersimpan,
                    onSimpan = { r ->
                        tersimpan = if (tersimpan.contains(r.id)) tersimpan - r.id else tersimpan + r.id
                    },
                    onArahkan = { onBukaPeta() },
                )
            }
        }

        // Kontrol suara/teks dipatok di bawah supaya selalu bisa dijangkau.
        //
        // Padding bawah ditambah TonjolanTombolVoice: kolom ini sekarang turun
        // sampai bibir bar merah (PaddingIsi), jadi teks lokasi paling bawah
        // digeser naik supaya tidak tertimpa tombol Voice AI yang menonjol
        // 20.dp ke atas bar. Tinggi area chat tidak berubah.
        Box(
            Modifier
                .fillMaxWidth()
                .background(V.bg)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 8.dp + TonjolanTombolVoice,
                )
        ) {
            KontrolBawah(
                modeTeks = modeTeks,
                mendengar = mendengar,
                memproses = vm.memproses,
                teksManual = teksManual,
                onTeksChange = { teksManual = it },
                onBicara = {
                    val punya = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (punya) mulaiDengar() else izinMic.launch(Manifest.permission.RECORD_AUDIO)
                },
                onJeda = {
                    tts?.stop()
                    sedangBicara = false
                    if (mendengar) {
                        recognizer.stopListening()
                        mendengar = false
                    }
                },
                onKirimTeks = { kirimTeks(teksManual) },
                onSaran = { teks -> kirimTeks(teks) },
                lokasiTeks = lokasiTeks,
            )
        }
    }
}

// ================= HEADER =================

@Composable
private fun HeaderVoice(
    statusTeks: String,
    modeTeks: Boolean,
    onModeChange: (Boolean) -> Unit,
    onKembali: () -> Unit,
    adaRiwayat: Boolean,
    onBersihkan: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(V.bg.copy(alpha = 0.96f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(V.lavender)
                .clickable(onClick = onKembali),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.ArrowBack, "Kembali", tint = V.ink, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Voice AI",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = V.ink,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(V.red))
                Spacer(Modifier.width(4.dp))
                Text(
                    statusTeks,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = V.red,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        if (adaRiwayat) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBersihkan),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    "Hapus riwayat",
                    tint = V.muted,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(2.dp))
        }
        Row(
            Modifier.clip(CircleShape).background(V.lavender).padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PilMode("Suara", !modeTeks, Icons.Rounded.Mic) { onModeChange(false) }
            PilMode("Teks", modeTeks, Icons.Rounded.Keyboard) { onModeChange(true) }
        }
    }
}

@Composable
private fun PilMode(label: String, aktif: Boolean, ikon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (aktif) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ikon, label, tint = if (aktif) V.red else V.muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (aktif) V.red else V.muted,
        )
    }
}

// ================= KARTU GELOMBANG =================

@Composable
private fun KartuGelombang(judul: String, aktif: Boolean, frekuensi: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(V.lavenderSoft)
            .padding(horizontal = 16.dp, vertical = 21.dp)
    ) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = (-48).dp, y = (-48).dp)
                .size(160.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0x40FF6B4A), Color.Transparent)),
                    CircleShape,
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 40.dp, y = 40.dp)
                .size(160.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0x4D6FFBBE), Color.Transparent)),
                    CircleShape,
                )
        )
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(10.dp).clip(CircleShape).background(V.red.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(V.red))
                }
                Spacer(Modifier.width(8.dp))
                Text(judul, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = V.ink)
            }
            Spacer(Modifier.height(16.dp))
            BatangGelombang(aktif = aktif, modifier = Modifier.fillMaxWidth().height(48.dp))
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GraphicEq, null, tint = V.green, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
                Text(frekuensi, fontSize = 12.sp, color = V.muted)
            }
        }
    }
}

@Composable
private fun BatangGelombang(aktif: Boolean, modifier: Modifier = Modifier) {
    // Tinggi relatif tiap batang, diambil dari SVG desain.
    val tinggiDasar = listOf(
        0.28f, 0.56f, 0.42f, 0.21f, 0.21f, 0.67f, 0.44f, 0.38f,
        0.48f, 0.46f, 0.83f, 0.73f, 0.38f, 0.58f, 0.19f, 0.21f,
    )
    val warna = listOf(V.red, V.orange, V.green)
    val transisi = rememberInfiniteTransition(label = "gelombang")

    Row(
        modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tinggiDasar.forEachIndexed { i, dasar ->
            val skala by transisi.animateFloat(
                initialValue = dasar * 0.55f,
                targetValue = if (aktif) dasar else dasar * 0.55f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 480 + (i % 5) * 90,
                        easing = FastOutSlowInEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "batang$i",
            )
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight(skala.coerceIn(0.08f, 1f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(warna[i % 3])
            )
        }
    }
}

// ================= GELEMBUNG DIALOG =================

@Composable
private fun GelembungUser(teks: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(16.dp))
                .background(V.red)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Mic, null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "ANDA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(teks, fontSize = 14.sp, lineHeight = 23.sp, color = Color.White)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(V.pink),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Person, null, tint = V.deep, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun GelembungAi(
    judul: String,
    isi: String,
    catatan: String?,
    memproses: Boolean,
    onUlangi: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(V.red, V.orange))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(16.dp)
        ) {
            Row(
                Modifier.clip(CircleShape).background(V.pink).padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = V.deep, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(judul, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = V.deep)
            }
            Spacer(Modifier.height(6.dp))
            if (memproses) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = V.red,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Menyusun jawaban...", fontSize = 14.sp, color = V.ink)
                }
            } else if (isi.isNotBlank()) {
                Text(isi, fontSize = 14.sp, lineHeight = 19.sp, color = V.ink)
            }
            if (catatan != null) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = V.green, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        catatan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = V.muted,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        Modifier.clickable(onClick = onUlangi),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = V.red, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Ulangi", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = V.red)
                    }
                }
            }
        }
    }
}

// ================= REKOMENDASI =================

@Composable
private fun BagianRekomendasi(
    restos: List<Restaurant>,
    jarak: (Restaurant) -> Double,
    tersimpan: Set<Int>,
    onSimpan: (Restaurant) -> Unit,
    onArahkan: (Restaurant) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Rekomendasi untukmu",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = V.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${restos.size} tempat",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = V.red,
            )
        }
        Spacer(Modifier.height(8.dp))
        if (restos.isEmpty()) {
            Text("Belum ada data resto.", fontSize = 12.sp, color = V.muted)
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                // Ruang ekstra di atas/bawah/kanan supaya bayangan kartu tidak
                // terpotong oleh batas LazyRow (yang meng-clip isinya).
                contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp, end = 8.dp),
            ) {
                items(restos, key = { it.id }) { r ->
                    KartuResto(
                        resto = r,
                        jarakKm = jarak(r),
                        tersimpan = tersimpan.contains(r.id),
                        onSimpan = { onSimpan(r) },
                        onArahkan = { onArahkan(r) },
                    )
                }
            }
        }
    }
}

@Composable
private fun KartuResto(
    resto: Restaurant,
    jarakKm: Double,
    tersimpan: Boolean,
    onSimpan: () -> Unit,
    onArahkan: () -> Unit,
) {
    val buka = JamBuka.sedangBuka(resto.openingHours)
    val bentuk = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .width(260.dp)
            .height(310.dp)
            // Garis tepi + bayangan lembut: kartunya putih di atas latar yang
            // juga hampir putih, jadi tanpa keduanya batas kartu tidak terlihat.
            // shadow() dipasang SEBELUM clip() supaya bayangannya digambar di
            // luar bentuk kartu, bukan terpotong di dalamnya.
            .shadow(elevation = 6.dp, shape = bentuk, clip = false)
            .clip(bentuk)
            .background(Color.White)
            .border(1.dp, V.garis, bentuk)
            .padding(8.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(V.lavender)
        ) {
            AsyncImage(
                model = resto.fotoGedungModel,
                contentDescription = resto.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (buka != null) {
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(if (buka) V.green else V.muted)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Schedule, null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (buka) "BUKA" else "TUTUP",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Star, null, tint = V.gold, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(2.dp))
                Text(resto.ratingText, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = V.ink)
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            resto.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = V.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Place, null, tint = V.muted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(2.dp))
            Text(
                formatJarak(jarakKm),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = V.muted,
            )
            Spacer(Modifier.width(8.dp))
            Text("•", fontSize = 12.sp, color = V.muted)
            Spacer(Modifier.width(8.dp))
            Text(
                resto.priceText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = V.red,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "${resto.category} • ${resto.address ?: resto.location}",
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = V.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(V.red)
                    .clickable(onClick = onArahkan),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Navigation, null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "Arahkan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(V.lavenderChip)
                    .clickable(onClick = onSimpan),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (tersimpan) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    "Simpan",
                    tint = V.ink,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

// ================= KONTROL BAWAH =================

@Composable
private fun KontrolBawah(
    modeTeks: Boolean,
    mendengar: Boolean,
    memproses: Boolean,
    teksManual: String,
    onTeksChange: (String) -> Unit,
    onBicara: () -> Unit,
    onJeda: () -> Unit,
    onKirimTeks: () -> Unit,
    onSaran: (String) -> Unit,
    lokasiTeks: String,
) {
    val saran = listOf(
        "Makan pedas yang halal",
        "Kopi dekat sini",
        "Budget 30 ribu",
        "Mie ayam terdekat",
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Baris contoh prompt. Tiap chip diberi garis tepi tipis + bayangan
        // supaya terbaca sebagai tombol yang bisa ditekan, bukan teks
        // mengambang. padding(vertical) memberi ruang agar bayangannya tidak
        // terpotong oleh batas area scroll.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            saran.forEach { teks ->
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, V.garis),
                    shadowElevation = 2.dp,
                    modifier = Modifier.clickable { onSaran(teks) },
                ) {
                    Text(
                        teks,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = V.muted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (modeTeks) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    if (teksManual.isEmpty()) {
                        Text("Tulis pertanyaan...", fontSize = 14.sp, color = V.muted)
                    }
                    BasicTextField(
                        value = teksManual,
                        onValueChange = onTeksChange,
                        textStyle = TextStyle(fontSize = 14.sp, color = V.ink),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(V.red, V.orange)))
                        .clickable(onClick = onKirimTeks),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Send, "Kirim", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        } else {
            // Dua kolom ini memakai tinggi area tombol yang SAMA (80dp) supaya
            // label "Bicara" dan "Jeda" duduk sejajar. Sebelumnya kolom Bicara
            // setinggi 80dp (karena halo) sementara Jeda 56dp, jadi teks Jeda
            // tampak melayang lebih rendah dan gayanya pun beda (tidak bold,
            // warna pudar). Sekarang keduanya pakai gaya label yang identik.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Top,
            ) {
                KolomKontrol(label = if (mendengar) "Mendengar..." else "Bicara") {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(V.orange.copy(alpha = 0.16f))
                        )
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(V.orange.copy(alpha = 0.26f))
                        )
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(V.red, V.orange)))
                                .clickable(enabled = !memproses, onClick = onBicara),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Mic, "Bicara", tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }
                }
                Spacer(Modifier.width(24.dp))
                KolomKontrol(label = "Jeda") {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, V.garis, CircleShape)
                            .clickable(onClick = onJeda),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Stop, "Jeda", tint = V.ink, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(lokasiTeks, fontSize = 11.sp, color = V.muted)
    }
}

/**
 * Satu tombol kontrol + label di bawahnya.
 *
 * Area tombol dikunci setinggi 80dp supaya dua kolom bersebelahan (Bicara &
 * Jeda) punya tinggi identik, sehingga labelnya otomatis sejajar. Tanpa ini
 * label akan bergeser mengikuti tinggi tombol masing-masing.
 */
@Composable
private fun KolomKontrol(label: String, tombol: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(80.dp), contentAlignment = Alignment.Center) { tombol() }
        Spacer(Modifier.height(8.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = V.ink)
    }
}

/** 0.173 -> "±173 m", 2.24 -> "±2.2 km" */
private fun formatJarak(km: Double): String = when {
    km == Double.MAX_VALUE -> "jarak ?"
    km < 1.0 -> "±" + (km * 1000).roundToInt() + " m"
    else -> "±" + String.format(Locale.US, "%.1f", km) + " km"
}
