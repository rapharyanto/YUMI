package org.umn.yumi.data.repository

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.umn.yumi.BuildConfig
import org.umn.yumi.data.model.Restaurant
import java.net.HttpURLConnection
import java.net.URL

/**
 * Otak Voice AI: Gemini (gemini-3.1-flash-lite).
 *
 * Daftar resto dari Supabase dikirim sebagai konteks, supaya rekomendasi
 * hanya berisi tempat yang benar-benar ada di database.
 */
class GeminiRepository {

    suspend fun tanya(pertanyaan: String, restos: List<Restaurant>): String =
        withContext(Dispatchers.IO) {
            check(BuildConfig.GEMINI_API_KEY.isNotBlank()) {
                "GEMINI_API_KEY belum diisi di local.properties"
            }

            // Kalau ada resto yang cocok dengan ucapan, kirim hanya itu.
            // Kalau tidak ada, kirim semua resto supaya Gemini bisa menawarkan alternatif.
            val cocok = RestoMatcher.cari(pertanyaan, restos)
            val konteks = if (cocok.isNotEmpty()) cocok else restos
            Log.d(TAG, "ucapan='$pertanyaan' cocok=${cocok.map { it.name }}")

            val daftar = konteks.joinToString("\n") { r ->
                "- ${r.name} | ${r.category} | ${r.priceText} | rating ${r.ratingText} | " +
                    "${if (r.isHalal) "halal" else "non-halal"} | ${r.address ?: r.location} | ${r.openingHours}"
            }

            val instruksi = """
                Kamu adalah asisten kuliner YUMI untuk area Gading Serpong, Tangerang.
                Jawab dalam Bahasa Indonesia yang singkat dan santai, maksimal 3 kalimat,
                karena jawabanmu akan dibacakan lewat suara.
                Daftar di bawah sudah disaring dari database dan berisi tempat yang dimaksud user.
                Jika user menyebut nama yang mirip dengan salah satu tempat di daftar
                (misalnya "Kopi Kenangan Ruko Bolsena" untuk "Kopi Kenangan"), anggap itu tempat yang sama.
                Jangan bilang tempat itu tidak ada kalau ada di daftar.
                Jangan mengarang nama tempat di luar daftar.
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
                JSONObject(teks)
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text").trim()
            } finally {
                conn.disconnect()
            }
        }

    private companion object {
        const val TAG = "VoiceAI"
    }
}
