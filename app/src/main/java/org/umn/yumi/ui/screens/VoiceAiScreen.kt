package org.umn.yumi.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.tts.UtteranceProgressListener
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.repository.GeminiRepository
import org.umn.yumi.ui.theme.YumiMutedText
import java.util.Locale

@Composable
fun VoiceAiScreen(restos: List<Restaurant>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Posisi perangkat: dipakai sebagai acuan jarak yang dikirim ke Gemini.
    val posisi = rememberPosisiUser()

    var status by remember { mutableStateOf("Tekan tombol lalu bicara, contoh: \"Mau makan pedas yang halal, budget 30 ribu\"") }
    var jawaban by remember { mutableStateOf<String?>(null) }
    var mendengar by remember { mutableStateOf(false) }
    var memproses by remember { mutableStateOf(false) }
    var sedangBicara by remember { mutableStateOf(false) }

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
                    override fun onStop(utteranceId: String?, interrupted: Boolean) { sedangBicara = false }
                })
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose { tts?.stop(); tts?.shutdown() }
    }

    /** Hentikan Gemini yang sedang bicara. */
    fun hentikanBicara() {
        tts?.stop()
        sedangBicara = false
    }

    val recognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }
    DisposableEffect(Unit) {
        onDispose { recognizer.destroy() }
    }

    fun mulaiDengar() {
        jawaban = null
        mendengar = true
        status = "Mendengarkan…"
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
                if (teks.isNullOrBlank()) {
                    status = "Suara tidak terdeteksi. Coba lagi."
                    return
                }
                status = "Kamu: \"$teks\""
                memproses = true
                scope.launch {
                    try {
                        val balasan = GeminiRepository().tanya(
                            pertanyaan = teks,
                            restos = restos,
                            userLat = posisi.lat,
                            userLng = posisi.lng,
                        )
                        jawaban = balasan
                        sedangBicara = true
                        tts?.speak(balasan, TextToSpeech.QUEUE_FLUSH, null, "yumi-ai")
                    } catch (e: Exception) {
                        jawaban = "Maaf, Voice AI sedang tidak bisa dipakai."
                    } finally {
                        memproses = false
                    }
                }
            }

            override fun onError(error: Int) {
                mendengar = false
                status = "Gagal mendengar (kode $error). Coba lagi."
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

    val izin = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan -> if (diizinkan) mulaiDengar() else status = "Izin mikrofon ditolak." }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Voice AI", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (posisi.dariGps) {
                "\uD83D\uDCCD GPS aktif: " + String.format(Locale.US, "%.4f", posisi.lat) +
                    ", " + String.format(Locale.US, "%.4f", posisi.lng)
            } else {
                "\uD83D\uDCCD GPS belum aktif, memakai titik UMN"
            },
            style = MaterialTheme.typography.labelMedium,
            color = YumiMutedText,
        )
        Spacer(Modifier.height(12.dp))
        Text(status, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(20.dp))

        if (memproses) CircularProgressIndicator()

        jawaban?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(20.dp))
        }

        Button(
            enabled = !mendengar && !memproses,
            onClick = {
                // Kalau Gemini sedang bicara, tombol ini menghentikannya saja.
                if (sedangBicara) {
                    hentikanBicara()
                    return@Button
                }
                val punya = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (punya) mulaiDengar() else izin.launch(Manifest.permission.RECORD_AUDIO)
            },
        ) {
            Text(
                when {
                    sedangBicara -> "⏹️ Stop"
                    mendengar -> "Mendengarkan…"
                    else -> "🎙️ Bicara"
                }
            )
        }
    }
}
