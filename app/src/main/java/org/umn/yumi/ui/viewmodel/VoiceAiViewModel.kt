package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.PesanChat
import org.umn.yumi.data.model.ReferensiLokasi
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.haversineKm
import org.umn.yumi.data.repository.GeminiRepository
import org.umn.yumi.data.repository.NiatTujuan
import org.umn.yumi.data.repository.RestaurantRepository
import org.umn.yumi.data.repository.RestoMatcher
import org.umn.yumi.data.repository.RiwayatChat

/**
 * State Voice AI.
 *
 * Pembagian tugasnya sengaja tegas:
 *  - KOTLIN yang memilih resto (deterministik, bisa diuji): jarak, filter, urutan.
 *  - GEMINI yang menyusun kalimat jawaban.
 *
 * Percakapan disimpan sebagai daftar [PesanChat] di [RiwayatChat], sehingga
 * seluruh riwayat bisa ditampilkan dan di-scroll seperti aplikasi chat.
 */
class VoiceAiViewModel : ViewModel() {

    private val repository = RestaurantRepository()
    private val gemini = GeminiRepository()

    var katalog by mutableStateOf<List<Restaurant>>(emptyList())
        private set
    var memuatKatalog by mutableStateOf(true)
        private set
    var offline by mutableStateOf(false)
        private set

    var posisiLat by mutableStateOf(ReferensiLokasi.LAT)
        private set
    var posisiLng by mutableStateOf(ReferensiLokasi.LNG)
        private set
    var dariGps by mutableStateOf(false)
        private set

    var pesan by mutableStateOf(RiwayatChat.semua())
        private set
    var memproses by mutableStateOf(false)
        private set
    var pesanError by mutableStateOf<String?>(null)
        private set
    var rekomendasi by mutableStateOf<List<Restaurant>>(emptyList())
        private set

    /** Pertanyaan terakhir yang diucapkan user, dipakai untuk filter carousel. */
    val pertanyaanTerakhir: String?
        get() = pesan.lastOrNull { it.dariUser }?.teks

    init {
        muatKatalog()
    }

    private fun muatKatalog() {
        viewModelScope.launch {
            memuatKatalog = true
            katalog = try {
                repository.getRestaurants().also { offline = false }
            } catch (e: Exception) {
                offline = true
                repository.getFallbackRestaurants()
            }
            memuatKatalog = false
            rekomendasi = pilihRekomendasi(pertanyaanTerakhir)
        }
    }

    fun perbaruiLokasi(lat: Double, lng: Double, dariGpsBaru: Boolean) {
        if (posisiLat == lat && posisiLng == lng && dariGps == dariGpsBaru) return
        posisiLat = lat
        posisiLng = lng
        dariGps = dariGpsBaru
        rekomendasi = pilihRekomendasi(pertanyaanTerakhir)
    }

    fun jarakKm(r: Restaurant): Double {
        val lat = r.lat ?: return Double.MAX_VALUE
        val lng = r.lng ?: return Double.MAX_VALUE
        return haversineKm(posisiLat, posisiLng, lat, lng)
    }

    fun tanya(teks: String) {
        val bersih = teks.trim()
        if (bersih.isEmpty() || memproses) return

        RiwayatChat.tambah(dariUser = true, teks = bersih)
        pesan = RiwayatChat.semua()
        pesanError = null
        memproses = true
        // Carousel langsung terisi dari database, tidak menunggu Gemini.
        rekomendasi = pilihRekomendasi(bersih)

        viewModelScope.launch {
            try {
                val jawaban = gemini.tanya(bersih, katalog, posisiLat, posisiLng)
                RiwayatChat.tambah(dariUser = false, teks = jawaban)
            } catch (e: Exception) {
                RiwayatChat.tambah(
                    dariUser = false,
                    teks = e.message ?: "Voice AI gagal dihubungi",
                    galat = true,
                )
                pesanError = e.message ?: "Voice AI gagal dihubungi"
            } finally {
                pesan = RiwayatChat.semua()
                memproses = false
            }
        }
    }

    /** Kirim ulang pertanyaan terakhir tanpa mengetik lagi. */
    fun ulangi() {
        val terakhir = pesan.lastOrNull { it.dariUser } ?: return
        tanya(terakhir.teks)
    }

    /** Hapus seluruh riwayat percakapan. */
    fun bersihkan() {
        RiwayatChat.kosongkan()
        pesan = emptyList()
        pesanError = null
        rekomendasi = pilihRekomendasi(null)
    }

    /**
     * Pilih resto untuk carousel. Deterministik dan tanpa network.
     * Urutan: nama yang disebut user -> filter kata kunci -> sisanya urut jarak.
     */
    fun pilihRekomendasi(teks: String?): List<Restaurant> {
        val dasar = katalog
        if (dasar.isEmpty()) return emptyList()
        if (teks.isNullOrBlank()) return urutTerdekat(dasar).take(MAKS)

        val cocok = RestoMatcher.cari(teks, dasar)
        val disaring = saringKataKunci(teks, dasar).ifEmpty { dasar }

        // Yang namanya disebut user selalu paling depan, sisa carousel diisi
        // pilihan lain supaya tidak pernah cuma menampilkan satu kartu.
        return (urutTerdekat(cocok) + urutTerdekat(disaring))
            .distinctBy { it.id }
            .take(MAKS)
    }

    /**
     * Kalau ucapan user berupa permintaan menuju resto tertentu
     * ("gw mau ke resto X", "tolong arahin ke X"), kembalikan restonya.
     * Dipakai layar untuk langsung membuka halaman detail.
     */
    fun restoTujuan(teks: String): Restaurant? {
        if (!NiatTujuan.adaNiat(teks)) return null
        return RestoMatcher.cari(teks, katalog).firstOrNull()
    }

    /** Filter deterministik dari kata kunci ucapan; tanpa network. */
    private fun saringKataKunci(teks: String, dasar: List<Restaurant>): List<Restaurant> {
        val t = teks.lowercase()
        var hasil = dasar
        if (t.contains("halal")) hasil = hasil.filter { it.isHalal }
        if (t.contains("kopi") || t.contains("cafe") || t.contains("kafe")) {
            hasil = hasil.filter { it.category.equals("Kafe", ignoreCase = true) }
        }
        if (t.contains("cepat saji") || t.contains("fast food")) {
            hasil = hasil.filter { it.category.equals("Cepat Saji", ignoreCase = true) }
        }
        val budget = POLA_BUDGET.find(t)?.groupValues?.get(1)?.toIntOrNull()
        if (budget != null) hasil = hasil.filter { (it.priceMin ?: 0) <= budget * 1000 }
        return hasil
    }

    private fun urutTerdekat(daftar: List<Restaurant>) = daftar.sortedBy { jarakKm(it) }

    private companion object {
        const val MAKS = 6
        val POLA_BUDGET = Regex("""(\d{1,3})\s*(?:rb|ribu|k)""")
    }
}
