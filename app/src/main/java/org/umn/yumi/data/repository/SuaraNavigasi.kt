package org.umn.yumi.data.repository

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.umn.yumi.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Suara navigasi GPS.
 *
 * Utamanya memakai Gemini TTS (model `*-tts` lewat API key yang sama dengan
 * Voice AI), sehingga kalimat navigasi terdengar natural, bukan suara robot
 * bawaan Android. Kalau jaringan gagal, otomatis jatuh ke TextToSpeech lokal
 * supaya navigasi tetap bersuara.
 */
class SuaraNavigasi(private val context: Context) {

    private var pemutar: MediaPlayer? = null
    private var suaraLokal: TextToSpeech? = null
    private var lokalSiap = false
    private var tertunda: String? = null
    private var terakhirDiucapkan: String? = null

    /**
     * Ucapkan [teks]. Kalimat yang sama persis tidak diulang supaya user
     * tidak mendengar instruksi yang sama berkali-kali.
     *
     * @return true kalau benar-benar diucapkan.
     */
    suspend fun ucapkan(teks: String, ulangi: Boolean = false): Boolean {
        val bersih = teks.trim()
        if (bersih.isEmpty()) return false
        if (!ulangi && bersih == terakhirDiucapkan) return false
        terakhirDiucapkan = bersih

        val audio = try {
            GeminiTts.sintesis(bersih)
        } catch (e: Exception) {
            Log.w(TAG, "Gemini TTS gagal (${e.message}), pakai TTS lokal")
            null
        }
        return if (audio != null) {
            putarWav(audio, bersih)
            true
        } else {
            ucapkanLokal(bersih)
            true
        }
    }

    /** Hentikan suara yang sedang berjalan. */
    fun hentikan() {
        try {
            pemutar?.stop()
        } catch (e: Exception) {
            // sudah berhenti
        }
        lepasPemutar()
        suaraLokal?.stop()
    }

    /** Bersihkan sumber daya; panggil saat layar ditinggalkan. */
    fun lepas() {
        hentikan()
        suaraLokal?.shutdown()
        suaraLokal = null
        lokalSiap = false
        terakhirDiucapkan = null
    }

    private suspend fun putarWav(wav: ByteArray, cadanganTeks: String) {
        val berkas = try {
            withContext(Dispatchers.IO) {
                File(context.cacheDir, "suara_navigasi.wav").apply { writeBytes(wav) }
            }
        } catch (e: Exception) {
            ucapkanLokal(cadanganTeks)
            return
        }

        withContext(Dispatchers.Main) {
            hentikan()
            try {
                pemutar = MediaPlayer().apply {
                    setDataSource(berkas.absolutePath)
                    setOnCompletionListener { lepasPemutar() }
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                Log.w(TAG, "MediaPlayer gagal: ${e.message}")
                lepasPemutar()
                ucapkanLokal(cadanganTeks)
            }
        }
    }

    private fun lepasPemutar() {
        try {
            pemutar?.release()
        } catch (e: Exception) {
            // abaikan
        }
        pemutar = null
    }

    private fun ucapkanLokal(teks: String) {
        if (!lokalSiap) {
            tertunda = teks
            siapkanTtsLokal()
            return
        }
        suaraLokal?.speak(teks, TextToSpeech.QUEUE_FLUSH, null, "yumi-navigasi")
    }

    private fun siapkanTtsLokal() {
        if (suaraLokal != null) return
        suaraLokal = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val hasil = suaraLokal?.setLanguage(Locale("id", "ID"))
                lokalSiap = hasil != TextToSpeech.LANG_MISSING_DATA &&
                    hasil != TextToSpeech.LANG_NOT_SUPPORTED
                if (!lokalSiap) {
                    // Bahasa Indonesia belum terpasang di perangkat; pakai default.
                    suaraLokal?.setLanguage(Locale.getDefault())
                    lokalSiap = true
                }
                tertunda?.let {
                    suaraLokal?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "yumi-navigasi")
                    tertunda = null
                }
            }
        }
    }

    private companion object {
        const val TAG = "SuaraNavigasi"
    }
}

/**
 * Pemanggil Gemini TTS.
 *
 * Model `gemini-3.8-flash-lite-tts` membalas audio WAV siap putar (24 kHz,
 * mono, 16-bit), jadi tidak perlu merakit ulang header PCM seperti model
 * `gemini-2.5-*-tts` yang mengembalikan L16 mentah.
 */
object GeminiTts {

    private const val MODEL = "gemini-3.8-flash-lite-tts"

    /** Nama suara Gemini: Kore = suara perempuan, jelas untuk navigasi. */
    private const val SUARA = "Kore"

    suspend fun sintesis(teks: String): ByteArray = withContext(Dispatchers.IO) {
        check(BuildConfig.GEMINI_API_KEY.isNotBlank()) { "GEMINI_API_KEY kosong" }

        val body = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", teks)),
                    )
                ),
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", SUARA),
                            ),
                        ),
                    )
                },
            )
        }

        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 20_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val kode = conn.responseCode
            val isi = (if (kode in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            if (kode !in 200..299) error("Gemini TTS HTTP $kode")

            val bagian = JSONObject(isi)
                .getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
            for (i in 0 until bagian.length()) {
                val inline = bagian.getJSONObject(i).optJSONObject("inlineData") ?: continue
                val b64 = inline.optString("data")
                if (b64.isNotEmpty()) return@withContext Base64.decode(b64, Base64.DEFAULT)
            }
            error("Gemini TTS tidak mengembalikan audio")
        } finally {
            conn.disconnect()
        }
    }
}
