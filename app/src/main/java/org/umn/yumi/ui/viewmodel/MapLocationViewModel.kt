package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.model.haversineKm
import org.umn.yumi.data.repository.Arahan
import org.umn.yumi.data.repository.EstimasiPerjalanan
import org.umn.yumi.data.repository.JenisManuver
import org.umn.yumi.data.repository.RestaurantRepository
import org.umn.yumi.data.repository.RuteHasil
import org.umn.yumi.data.repository.RuteRepository
import org.umn.yumi.data.repository.WilayahRepository
import org.umn.yumi.data.repository.formatJarakPendek

/**
 * Halaman rute (Peta) untuk satu restoran.
 *
 * Alur: Detail Resto -> "Buka Rute" -> layar ini dengan `restoId` yang dipilih.
 * Rute dihitung dari posisi user sekarang ke koordinat resto itu, jadi panah
 * navigasi selalu mengarah ke resto yang benar.
 */
class MapLocationViewModel : ViewModel() {

    private val repoResto = RestaurantRepository()
    private val repoRute = RuteRepository()
    private val repoWilayah = WilayahRepository()

    // ---- Resto tujuan ----
    var resto by mutableStateOf<Restaurant?>(null)
        private set
    var memuatResto by mutableStateOf(false)
        private set
    var galatResto by mutableStateOf<String?>(null)
        private set

    // ---- Posisi user ----
    var latUser by mutableStateOf(0.0)
        private set
    var lngUser by mutableStateOf(0.0)
        private set
    var dariGps by mutableStateOf(false)
        private set
    private var posisiTerpakai: Pair<Double, Double>? = null
    private var posisiWilayah: Pair<Double, Double>? = null

    // ---- Wilayah (kecamatan + nama jalan user) ----
    var kecamatan by mutableStateOf<String?>(null)
        private set
    var jalanUser by mutableStateOf<String?>(null)
        private set

    // ---- Rute ----
    var rute by mutableStateOf<RuteHasil?>(null)
        private set
    var galatRute by mutableStateOf<String?>(null)
        private set

    /**
     * Rute per moda transportasi. Tiap moda punya hasil sendiri dari mesin
     * rute (jarak, waktu, bahkan bentuk garis bisa beda), jadi disimpan di
     * sini supaya pindah-pindah tombol tidak perlu menembak server terus.
     */
    private val cacheRute = mutableStateMapOf<TransportMode, RuteHasil>()

    /** Moda yang rutenya sedang diambil dari server (null = tidak ada). */
    var memuatMode by mutableStateOf<TransportMode?>(null)
        private set

    /** true kalau ada permintaan rute yang sedang berjalan. */
    val memuatRute: Boolean
        get() = memuatMode != null

    // ---- Status navigasi ----
    var mode by mutableStateOf(TransportMode.WALK)
        private set
    var suaraAktif by mutableStateOf(false)
        private set
    var navigasiAktif by mutableStateOf(false)
        private set
    var indeksArahan by mutableStateOf(0)
        private set
    var jarakKeArahan by mutableStateOf(0.0)
        private set
    var tiba by mutableStateOf(false)
        private set

    /**
     * Penanda untuk memicu pengucapan ulang arahan pertama saat user menekan
     * "Mulai Navigasi". Dipakai sebagai key LaunchedEffect supaya suara keluar
     * tepat sekali, bukan dobel.
     */
    var pemicuUlang by mutableStateOf(0)
        private set

    private var idTerakhir: Int? = null

    /** Penanda prefetch tiga moda sudah dijalankan untuk rute saat ini. */
    private var sudahPratinjau = false

    /** Arahan yang sedang ditampilkan / diucapkan. */
    val arahanSekarang: Arahan?
        get() = rute?.arahan?.getOrNull(indeksArahan)

    /** Label chip lokasi di header: kecamatan posisi user sekarang. */
    val labelLokasi: String
        get() = kecamatan ?: if (dariGps) "Lokasi kamu" else "GPS belum aktif"

    val jarakMeter: Double
        get() = rute?.jarakMeter ?: 0.0

    fun muat(restoId: Int) {
        if (idTerakhir == restoId && resto != null) return
        idTerakhir = restoId
        memuatResto = true
        galatResto = null
        // Resto baru: buang rute & prefetch resto sebelumnya.
        cacheRute.clear()
        sudahPratinjau = false
        viewModelScope.launch {
            try {
                val hasil = repoResto.getRestaurantById(restoId)
                if (hasil == null) {
                    galatResto = "Restoran tidak ditemukan di database."
                } else {
                    resto = hasil
                    // Kalau posisi user sudah ada, langsung hitung rute.
                    posisiTerpakai?.let { (lat, lng) -> hitungRute(lat, lng) }
                }
            } catch (e: Exception) {
                galatResto = e.message ?: e.javaClass.simpleName
            } finally {
                memuatResto = false
            }
        }
    }

    /**
     * Dipanggil setiap layar mendapat posisi baru dari GPS.
     * Rute hanya dihitung ulang kalau user benar-benar berpindah jauh,
     * supaya tidak membanjiri server rute.
     */
    fun perbaruiPosisi(lat: Double, lng: Double, dariGpsBaru: Boolean) {
        latUser = lat
        lngUser = lng
        dariGps = dariGpsBaru

        // Nama kecamatan/jalan cukup diperbarui tiap ±200 m.
        val jauhWilayah = posisiWilayah
            ?.let { haversineKm(it.first, it.second, lat, lng) > 0.2 } ?: true
        if (jauhWilayah) {
            posisiWilayah = lat to lng
            viewModelScope.launch {
                val w = repoWilayah.cari(lat, lng)
                if (w != null) {
                    kecamatan = w.kecamatan
                    jalanUser = w.jalan
                }
            }
        }

        // Rute dihitung ulang kalau user sudah bergerak cukup jauh. Saat
        // navigasi berjalan, ambangnya diperbesar supaya tidak menembak server
        // rute tiap beberapa detik — cukup geser penunjuk belokan saja.
        val ambangKm = if (navigasiAktif) 0.5 else 0.2
        val jauhRute = posisiTerpakai
            ?.let { haversineKm(it.first, it.second, lat, lng) > ambangKm } ?: true
        if (jauhRute) {
            posisiTerpakai = lat to lng
            // Hanya rute moda aktif yang dihitung ulang; dua moda lain tetap
            // dipakai dari cache supaya angkanya tidak berkedip jadi "…".
            cacheRute.remove(mode)
            hitungRute(lat, lng, mode)
        } else {
            perbaruiJarakArahan(lat, lng)
        }
    }

    private fun hitungRute(lat: Double, lng: Double, modeTarget: TransportMode = mode) {
        val tujuan = resto ?: return
        val latTujuan = tujuan.lat ?: run {
            galatRute = "Restoran ini belum punya koordinat di database."
            return
        }
        val lngTujuan = tujuan.lng ?: return

        memuatMode = modeTarget
        galatRute = null
        viewModelScope.launch {
            try {
                val hasil = repoRute.cariRute(lat, lng, latTujuan, lngTujuan, modeTarget)
                cacheRute[modeTarget] = hasil
                // Hanya pasang ke layar kalau modanya masih yang dipilih user
                // (bisa saja user sudah pindah tombol saat request berjalan).
                if (modeTarget == mode) {
                    terapkanRute(hasil)
                    // Sekalian isi rute dua moda lain di latar belakang supaya
                    // ketiga tombol menampilkan waktu yang benar-benar dari
                    // mesin rute, bukan perkiraan kasar.
                    if (hasil.dariServer) pratinjauModeLain(lat, lng)
                }
                if (!hasil.dariServer) {
                    galatRute = "Server rute tidak terjangkau, menampilkan garis lurus."
                }
            } catch (e: Exception) {
                galatRute = e.message ?: e.javaClass.simpleName
            } finally {
                if (memuatMode == modeTarget) memuatMode = null
            }
        }
    }

    /** Pasang rute ke layar dan reset penunjuk arahan ke awal perjalanan. */
    private fun terapkanRute(hasil: RuteHasil) {
        rute = hasil
        indeksArahan = 0
        jarakKeArahan = hasil.arahan.firstOrNull()?.jarakMeter ?: hasil.jarakMeter
    }

    /**
     * Hitung rute dua moda lainnya di latar belakang (sekali per rute).
     * Tanpa ini, tombol yang belum ditekan hanya menampilkan perkiraan kasar.
     */
    private fun pratinjauModeLain(lat: Double, lng: Double) {
        if (sudahPratinjau) return
        val tujuan = resto ?: return
        val latTujuan = tujuan.lat ?: return
        val lngTujuan = tujuan.lng ?: return
        sudahPratinjau = true
        viewModelScope.launch {
            for (m in TransportMode.values()) {
                if (m == mode || cacheRute.containsKey(m)) continue
                try {
                    cacheRute[m] = repoRute.cariRute(lat, lng, latTujuan, lngTujuan, m)
                } catch (e: Exception) {
                    // Gagal prefetch bukan masalah: nanti dihitung saat
                    // tombolnya benar-benar ditekan.
                }
            }
        }
    }

    /** Geser indeks arahan begitu user melewati titik belokan. */
    private fun perbaruiJarakArahan(lat: Double, lng: Double) {
        val daftar = rute?.arahan ?: return
        if (daftar.isEmpty()) return

        while (indeksArahan < daftar.lastIndex) {
            val titik = daftar[indeksArahan].titik
            val meter = haversineKm(lat, lng, titik.latitude, titik.longitude) * 1000
            if (meter > 30) break
            indeksArahan++
        }

        val sekarang = daftar.getOrNull(indeksArahan) ?: return
        jarakKeArahan = haversineKm(lat, lng, sekarang.titik.latitude, sekarang.titik.longitude) * 1000

        // Sudah sampai: arahan terakhir bertipe TIBA dan jaraknya tinggal dekat.
        if (sekarang.jenis == JenisManuver.TIBA && jarakKeArahan < 60) {
            tiba = true
            navigasiAktif = false
        }
    }

    /**
     * Ganti moda transportasi. Kalau rute moda itu belum ada di cache,
     * ambil dari mesin rute sekarang (pakai profil moda yang sesuai).
     */
    fun pilihMode(baru: TransportMode) {
        if (mode == baru && rute != null) return
        mode = baru
        val tersimpan = cacheRute[baru]
        if (tersimpan != null) {
            terapkanRute(tersimpan)
            galatRute = if (!tersimpan.dariServer) {
                "Server rute tidak terjangkau, menampilkan garis lurus."
            } else {
                null
            }
            return
        }
        // Belum ada: hitung khusus untuk moda ini.
        posisiTerpakai?.let { (lat, lng) -> hitungRute(lat, lng, baru) }
    }

    fun aturSuara(aktif: Boolean) {
        suaraAktif = aktif
    }

    fun mulaiNavigasi() {
        navigasiAktif = true
        tiba = false
        indeksArahan = 0
        rute?.arahan?.firstOrNull()?.let { jarakKeArahan = it.jarakMeter }
        pemicuUlang++
    }

    fun hentikanNavigasi() {
        navigasiAktif = false
    }

    fun tutupModalTiba() {
        tiba = false
    }

    /** User menekan "Tiba di Lokasi" — tampilkan modal ucapan sampai. */
    fun tandaiTiba() {
        tiba = true
        navigasiAktif = false
    }

    /**
     * Teks jarak + estimasi waktu untuk mode yang sedang dipilih.
     * Waktu diambil dari durasi mesin rute moda itu (bukan asumsi kecepatan),
     * jadi angka jalan kaki & mobil memang berbeda sesuai rutenya.
     */
    fun ringkasanEta(modePilihan: TransportMode = mode): String {
        val aktif = cacheRute[modePilihan] ?: rute.takeIf { modePilihan == mode }
            ?: return "Menghitung rute…"
        if (aktif.jarakMeter <= 0.0) return "Menghitung rute…"
        val waktu = if (aktif.durasiDetik > 0.0) {
            EstimasiPerjalanan.teksPanjangDariDetik(aktif.durasiDetik)
        } else {
            EstimasiPerjalanan.teksPanjang(aktif.jarakMeter, modePilihan)
        }
        return "${formatJarakPendek(aktif.jarakMeter)} • $waktu"
    }

    /** "5 mnt" untuk tombol mode — hasil rute moda itu kalau sudah ada. */
    fun etaRingkas(modePilihan: TransportMode): String {
        cacheRute[modePilihan]?.takeIf { it.durasiDetik > 0.0 }?.let {
            return EstimasiPerjalanan.teksDariDetik(it.durasiDetik)
        }
        if (memuatMode == modePilihan) return "…"
        // Belum dihitung: tampilkan perkiraan kasar dulu supaya tombol tidak kosong.
        val meter = rute?.jarakMeter ?: 0.0
        if (meter <= 0.0) return "…"
        return EstimasiPerjalanan.teksPendek(meter, modePilihan)
    }

    /**
     * Ringkasan jalan: "Jl. tempat user sekarang > Jl. berikutnya > Resto".
     * Diambil dari nama jalan pada rute OSM, bukan teks karangan.
     */
    val ringkasanJalan: List<String>
        get() {
            val hasil = mutableListOf<String>()
            hasil += jalanUser ?: "Lokasi kamu"
            rute?.arahan
                ?.map { it.namaJalan }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?.take(2)
                ?.forEach { if (!hasil.contains(it)) hasil += it }
            resto?.let { hasil += it.name }
            return hasil
        }
}
