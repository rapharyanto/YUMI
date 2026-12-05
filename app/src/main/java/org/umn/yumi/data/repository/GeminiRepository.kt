package org.umn.yumi.data.repository

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.umn.yumi.BuildConfig
import org.umn.yumi.data.model.ReferensiLokasi
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.haversineKm
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Otak Voice AI: Gemini (gemini-3.1-flash-lite).
 *
 * Daftar resto dari Supabase dikirim sebagai konteks, supaya rekomendasi
 * hanya berisi tempat yang benar-benar ada di database.
 */
class GeminiRepository {

    suspend fun tanya(
        pertanyaan: String,
        restos: List<Restaurant>,
        userLat: Double = ReferensiLokasi.LAT,
        userLng: Double = ReferensiLokasi.LNG,
    ): String =
        withContext(Dispatchers.IO) {
            check(BuildConfig.GEMINI_API_KEY.isNotBlank()) {
                "GEMINI_API_KEY belum diisi di local.properties"
            }

            // Resto yang cocok ditaruh paling depan supaya Gemini lebih fokus,
            // TAPI seluruh katalog tetap ikut dikirim. Dulu resto lain dibuang,
            // sehingga Gemini yakin tempat yang tidak ada di potongan itu memang
            // tidak ada, padahal masih ada di database.
            val cocok = RestoMatcher.cari(pertanyaan, restos)
            val idCocok = cocok.map { it.id }.toSet()

            // Jarak dihitung di sini (Kotlin), BUKAN oleh Gemini. Model bahasa lemah
            // dalam aritmatika, jadi hasilnya dikirim sebagai fakta siap pakai.
            val berjarak = restos.map { r ->
                val lat = r.lat
                val lng = r.lng
                val km = if (lat != null && lng != null) {
                    haversineKm(userLat, userLng, lat, lng)
                } else {
                    Double.MAX_VALUE
                }
                r to km
            }

            // Nama yang disebut user tetap paling atas, sisanya urut jarak terdekat.
            val konteks = berjarak.sortedWith(
                compareBy({ if (it.first.id in idCocok) 0 else 1 }, { it.second })
            )

            Log.d(
                TAG,
                "ucapan='$pertanyaan' cocok=${cocok.map { it.name }} " +
                    "lokasi=($userLat,$userLng) terkirim=${konteks.size}",
            )

            val daftar = konteks.joinToString("\n") { (r, km) ->
                "- ${r.name} | ${r.category} | ${r.priceText} | rating ${r.ratingText} | " +
                    "${if (r.isHalal) "halal" else "non-halal"} | ${r.address ?: r.location} | " +
                    "${r.openingHours} | ${formatJarak(km)}"
            }

            val instruksi = """
                Kamu adalah asisten kuliner YUMI untuk area Gading Serpong, Tangerang.
                Jawab dalam Bahasa Indonesia yang singkat dan santai, maksimal 3 kalimat,
                karena jawabanmu akan dibacakan lewat suara.
                Tulis jawaban sebagai teks biasa, TANPA format Markdown: jangan memakai tanda
                bintang (*), garis bawah (_), pagar (#), atau backtick (`). Nama tempat ditulis
                apa adanya tanpa penekanan, karena tanda-tanda itu ikut terbaca oleh suara.
                Daftar di bawah adalah katalog YUMI; tempat yang paling relevan diletakkan paling atas.
                Jika user menyebut nama yang mirip dengan salah satu tempat di daftar
                (misalnya "Kopi Kenangan Ruko Bolsena" untuk "Kopi Kenangan"), anggap itu tempat yang sama.
                Jika tempat yang diminta TIDAK ADA di daftar, katakan bahwa tempat itu belum
                terdaftar di YUMI, lalu tawarkan alternatif dari daftar. Jangan bilang tempat itu
                tidak ada di dunia nyata, dan jangan mengarang nama tempat di luar daftar.

                POSISI USER SAAT INI: latitude $userLat, longitude $userLng (dibaca dari GPS perangkat).
                Kolom paling akhir setiap baris adalah jarak tempat itu dari posisi user, dan
                SUDAH dihitung oleh aplikasi. Pakai angka itu apa adanya; JANGAN menghitung jarak
                sendiri. Kalau user bertanya tempat terdekat atau "dekat sini", pilih yang angka
                jaraknya paling kecil dan sebutkan jaraknya.
                Kalau user minta diarahkan, balas dengan konfirmasi singkat, misalnya
                "Oke, saya arahkan ke <nama tempat>", dan sebut nama tempat persis seperti di daftar.

                DAFTAR TEMPAT:
                $daftar
            """.trimIndent()

            val body = JSONObject().apply {
                put("systemInstruction", JSONObject().put(
                    "parts", JSONArray().put(JSONObject().put("text", instruksi))
                ))
                put("contents", JSONArray().put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", pertanyaan)))
                }))
            }

            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", BuildConfig.GEMINI_API_KEY)
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                val kode = conn.responseCode
                val teks = (if (kode in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (kode !in 200..299) error("Gemini HTTP $kode")
                val jawaban = JSONObject(teks)
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text").trim()

                // Gemini kadang tetap menulis **tebal** walau prompt sudah melarang.
                // Tanda bintang itu ikut tampil di gelembung chat dan ikut dibacakan
                // TTS, jadi dibersihkan di sini sebelum disimpan ke riwayat.
                FormatTeksAi.bersihkanMarkdown(jawaban)
            } finally {
                conn.disconnect()
            }
        }

    /** Ubah jarak kilometer jadi teks yang enak dibaca Gemini & diucapkan TTS. */
    private fun formatJarak(km: Double): String = when {
        km == Double.MAX_VALUE -> "jarak tidak diketahui"
        km < 1.0 -> "\u00b1" + (km * 1000).roundToInt() + " m dari user"
        else -> "\u00b1" + String.format(Locale.US, "%.1f", km) + " km dari user"
    }

    private companion object {
        const val TAG = "VoiceAI"
    }
}
