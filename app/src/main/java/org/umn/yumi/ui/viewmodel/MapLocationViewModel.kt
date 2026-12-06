package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.model.haversineKm
import org.umn.yumi.data.navigasi.ArahHadap
import org.umn.yumi.data.navigasi.Belokan
import org.umn.yumi.data.navigasi.Kemajuan
import org.umn.yumi.data.navigasi.NavigasiEngine
import org.umn.yumi.data.navigasi.Pengumuman
import org.umn.yumi.data.navigasi.SumberArah
import org.umn.yumi.data.navigasi.formatDurasiNavigasi
import org.umn.yumi.data.navigasi.formatJamTiba
import org.umn.yumi.data.navigasi.formatJarakNavigasi
import org.umn.yumi.data.repository.Arahan
import org.umn.yumi.data.repository.EstimasiPerjalanan
import org.umn.yumi.data.repository.RestaurantRepository
import org.umn.yumi.data.repository.RuteHasil
import org.umn.yumi.data.repository.RuteRepository
import org.umn.yumi.data.repository.WilayahRepository
import org.umn.yumi.data.repository.formatJarakPendek
import org.umn.yumi.data.repository.hitungBearing
import org.umn.yumi.data.repository.susunInstruksi

/**
 * Halaman rute (Peta) untuk satu restoran.
 *
 * Alur: Detail Resto -> "Buka Rute" -> layar ini dengan `restoId` yang dipilih.
 * Rute dihitung dari posisi user sekarang ke koordinat resto itu, jadi panah
 * navigasi selalu mengarah ke resto yang benar.
 *
 * Layar ini punya dua fase:
 * - **FASE 1 (rute)**: peta + ringkasan + pilih moda transportasi.
 * - **FASE 2 (navigasi)**: HUD turn-by-turn. Seluruh perhitungan belokan
 *   didelegasikan ke [NavigasiEngine] supaya bisa diuji tanpa Android.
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

    /** Arah garis rute pada posisi user — dipakai peta FASE 1. */
    var bearing by mutableStateOf(0f)
        private set

    /** true kalau ada permintaan rute yang sedang berjalan. */
    val memuatRute: Boolean
        get() = memuatMode != null

    // ---- Moda ----
    var mode by mutableStateOf(TransportMode.WALK)
        private set

    // =================================================================
    // FASE 2 — state navigasi
    // =================================================================

    /** true = HUD navigasi penuh sedang tampil. */
    var navigasiAktif by mutableStateOf(false)
        private set

    /** Keadaan navigasi terakhir: jarak ke belokan, sisa jarak, ETA, progres. */
    var kemajuan by mutableStateOf<Kemajuan?>(null)
        private set

    /** Arah hadap user yang sudah dihaluskan (0 = utara). */
    var heading by mutableStateOf(0f)
        private set

    /** Dari mana [heading] diambil — UI menandai sumbernya (GPS/kompas). */
    var sumberArah by mutableStateOf(SumberArah.TIDAK_ADA)
        private set

    /** Azimuth kompas mentah terakhir (null = sensor belum memberi data). */
    var kompasDerajat by mutableStateOf<Float?>(null)
        private set
    var kompasAkurasi by mutableStateOf(0)
        private set

    /** Kecepatan user (m/s) menurut GPS. */
    var kecepatan by mutableStateOf(0.0)
        private set

    /** Akurasi GPS (meter) — makin kecil makin bagus. */
    var akurasiGps by mutableStateOf(0f)
        private set

    /** true = aplikasi sedang menghitung rute baru karena user keluar jalur. */
    var sedangRuteUlang by mutableStateOf(false)
        private set

    /** Potongan rute yang sudah dilalui (digambar abu-abu). */
    var titikDilalui by mutableStateOf<List<GeoPoint>>(emptyList())
        private set

    /** Potongan rute yang masih harus dilalui (digambar coral). */
    var titikTersisa by mutableStateOf<List<GeoPoint>>(emptyList())
        private set

    /** Kalimat yang harus diucapkan sekarang; [suaraPemicu] naik tiap kali. */
    var suaraTeks by mutableStateOf<String?>(null)
        private set
    var suaraPemicu by mutableStateOf(0)
        private set

    var suaraAktif by mutableStateOf(false)
        private set
    var tiba by mutableStateOf(false)
        private set

    private var mesin: NavigasiEngine? = null
    private var pengumuman: Pengumuman? = null
    private var headingTerakhir: Float? = null
    private var terakhirRuteUlang = 0L
    private var idTerakhir: Int? = null
    private var sudahPratinjau = false

    /** Daftar belokan rute aktif — dipakai HUD untuk "lalu …". */
    val belokan: List<Belokan>
        get() = mesin?.belokan ?: emptyList()

    /** Belokan pertama (FASE 1 memakai ini untuk kartu "langkah selanjutnya"). */
    val arahanSekarang: Arahan?
        get() = rute?.arahan?.firstOrNull()

    /** Jarak menuju belokan pertama (FASE 1). */
    val jarakKeArahan: Double
        get() = rute?.arahan?.firstOrNull()?.jarakMeter ?: 0.0

    /** Label chip lokasi di header: kecamatan posisi user sekarang. */
    val labelLokasi: String
        get() = kecamatan ?: if (dariGps) "Lokasi kamu" else "GPS belum aktif"

    val jarakMeter: Double
        get() = rute?.jarakMeter ?: 0.0

    // =================================================================
    // Memuat resto & rute (FASE 1)
    // =================================================================

    fun muat(restoId: Int) {
        if (idTerakhir == restoId && resto != null) return
        idTerakhir = restoId
        memuatResto = true
        galatResto = null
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
     *
     * Saat navigasi berjalan, alurnya BERBEDA TOTAL dari FASE 1: rute tidak
     * pernah dihitung ulang hanya karena user bergerak (dulu itu yang membuat
     * penunjuk belokan reset ke awal tiap 500 m). Rute hanya dihitung ulang
     * kalau user benar-benar keluar jalur.
     */
    fun perbaruiPosisi(
        lat: Double,
        lng: Double,
        dariGpsBaru: Boolean,
        arahGps: Float? = null,
        kecepatanMps: Double = 0.0,
        akurasiMeter: Float = 0f,
    ) {
        latUser = lat
        lngUser = lng
        dariGps = dariGpsBaru
        kecepatan = kecepatanMps
        akurasiGps = akurasiMeter

        if (navigasiAktif) {
            perbaruiNavigasi(lat, lng, arahGps)
            return
        }

        // ---------------- FASE 1: ringkasan rute ----------------
        val titikArah = arahanSekarang?.titik
        if (titikArah != null) {
            bearing = hitungBearing(lat, lng, titikArah.latitude, titikArah.longitude)
        } else {
            val latTujuan = resto?.lat
            val lngTujuan = resto?.lng
            if (latTujuan != null && lngTujuan != null) {
                bearing = hitungBearing(lat, lng, latTujuan, lngTujuan)
            }
        }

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

        // Rute dihitung ulang kalau user bergerak cukup jauh (khusus FASE 1 —
        // di sini user memang sedang melihat pratinjau, belum berjalan).
        val jauhRute = posisiTerpakai
            ?.let { haversineKm(it.first, it.second, lat, lng) > 0.2 } ?: true
        if (jauhRute) {
            posisiTerpakai = lat to lng
            cacheRute.remove(mode)
            hitungRute(lat, lng, mode)
        }
    }

    /** Dipanggil UI tiap sensor kompas memberi nilai baru. */
    fun perbaruiKompas(derajat: Float?, akurasi: Int) {
        kompasDerajat = derajat
        kompasAkurasi = akurasi

        // Saat user diam atau jalan pelan, GPS tidak punya arah yang layak
        // dipercaya — di sinilah kompas dipakai, persis seperti Google Maps
        // yang panahnya ikut arah HP ketika berhenti.
        if (!navigasiAktif || derajat == null) return
        if (kecepatan >= ArahHadap.KECEPATAN_MIN_GPS) return

        val (h, sumber) = ArahHadap.gabung(
            arahGps = null,
            arahKompas = derajat,
            kecepatan = kecepatan,
            arahRute = kemajuan?.arahRute ?: heading,
            sebelumnya = headingTerakhir,
        )
        heading = h
        headingTerakhir = h
        sumberArah = sumber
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

    /**
     * Pasang rute ke layar. Kalau navigasi sedang berjalan (mis. user ganti
     * moda di tengah jalan), mesin navigasi ikut dibangun ulang dari rute baru.
     */
    private fun terapkanRute(hasil: RuteHasil) {
        rute = hasil
        if (navigasiAktif) {
            val baru = NavigasiEngine(hasil, mode)
            mesin = baru
            pengumuman?.reset()
            kemajuan = baru.perbarui(latUser, lngUser)
            titikDilalui = baru.bagianDilalui()
            titikTersisa = baru.bagianTersisa()
        }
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

    // =================================================================
    // FASE 2 — navigasi
    // =================================================================

    fun aturSuara(aktif: Boolean) {
        suaraAktif = aktif
    }

    fun mulaiNavigasi() {
        val aktifRute = rute ?: return
        if (aktifRute.titik.size < 2) return

        val baru = NavigasiEngine(aktifRute, mode)
        mesin = baru
        pengumuman = Pengumuman(mode).apply { reset() }
        navigasiAktif = true
        tiba = false
        terakhirRuteUlang = 0L

        val k = baru.perbarui(latUser, lngUser)
        kemajuan = k
        titikDilalui = baru.bagianDilalui()
        titikTersisa = baru.bagianTersisa()

        // Arah awal = arah garis rute. Setelah GPS/kompas masuk, nilainya
        // digantikan oleh ArahHadap.gabung().
        heading = k.arahRute
        headingTerakhir = k.arahRute
        sumberArah = SumberArah.RUTE

        // Ucapkan instruksi pertama begitu navigasi dimulai, supaya user
        // langsung tahu harus ke mana tanpa melihat layar.
        pengumuman?.pembuka(k, baru.belokan)?.let { ucapkan(it) }
    }

    fun hentikanNavigasi() {
        navigasiAktif = false
        kemajuan = null
        mesin = null
        pengumuman = null
        headingTerakhir = null
        sumberArah = SumberArah.TIDAK_ADA
        titikDilalui = emptyList()
        titikTersisa = emptyList()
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
     * Satu langkah navigasi: proyeksikan posisi ke rute, perbarui arah hadap,
     * cek keluar jalur, lalu putuskan apakah ada yang perlu diucapkan.
     */
    private fun perbaruiNavigasi(lat: Double, lng: Double, arahGps: Float?) {
        val m = mesin ?: return

        val k = m.perbarui(lat, lng)
        kemajuan = k
        titikDilalui = m.bagianDilalui()
        titikTersisa = m.bagianTersisa()

        val (h, sumber) = ArahHadap.gabung(
            arahGps = arahGps,
            arahKompas = kompasDerajat,
            kecepatan = kecepatan,
            arahRute = k.arahRute,
            sebelumnya = headingTerakhir,
        )
        heading = h
        headingTerakhir = h
        sumberArah = sumber

        // Keluar jalur -> hitung rute baru dari posisi sekarang. Dibatasi
        // sekali per 12 detik supaya tidak menembak server terus.
        if (m.perluRuteUlang && !sedangRuteUlang &&
            System.currentTimeMillis() - terakhirRuteUlang > 12_000L
        ) {
            hitungRuteUlang(lat, lng)
        }

        // Suara: hanya diucapkan saat melewati ambang jarak tertentu.
        pengumuman?.untuk(k, m.belokan)?.let { ucapkan(it) }

        if (k.tiba) tandaiTiba()
    }

    /** Hitung rute baru dari posisi user sekarang ke tujuan (reroute). */
    private fun hitungRuteUlang(lat: Double, lng: Double) {
        val tujuan = resto ?: return
        val latTujuan = tujuan.lat ?: return
        val lngTujuan = tujuan.lng ?: return

        sedangRuteUlang = true
        terakhirRuteUlang = System.currentTimeMillis()
        viewModelScope.launch {
            try {
                val hasil = repoRute.cariRute(lat, lng, latTujuan, lngTujuan, mode)
                if (hasil.dariServer && hasil.titik.size >= 2) {
                    rute = hasil
                    cacheRute[mode] = hasil
                    val baru = NavigasiEngine(hasil, mode)
                    mesin = baru
                    pengumuman?.reset()
                    val k = baru.perbarui(lat, lng)
                    kemajuan = k
                    titikDilalui = baru.bagianDilalui()
                    titikTersisa = baru.bagianTersisa()
                    ucapkan(
                        "Rute baru sudah dihitung. " +
                            (pengumuman?.pembuka(k, baru.belokan) ?: "Lanjutkan perjalanan")
                    )
                }
            } catch (e: Exception) {
                // Gagal reroute: biarkan rute lama, coba lagi 12 detik lagi.
            } finally {
                sedangRuteUlang = false
            }
        }
    }

    private fun ucapkan(teks: String) {
        suaraTeks = teks
        suaraPemicu++
    }

    // =================================================================
    // Angka siap tampil
    // =================================================================

    /** Sisa jarak yang masih harus ditempuh. */
    fun jarakSisaMeter(): Double = kemajuan?.jarakSisaMeter ?: rute?.jarakMeter ?: 0.0

    /**
     * Kalimat instruksi yang berlaku SEKARANG.
     * Dipakai tombol speaker untuk mengulang arahan tanpa menunggu ambang
     * jarak berikutnya.
     */
    fun instruksiSekarang(): String? {
        val k = kemajuan
        val b = belokan.getOrNull(k?.indeksBelokan ?: 0)
        if (k != null && b != null) {
            return susunInstruksi(b.arahan.jenis, b.arahan.namaJalan, k.jarakKeBelokanMeter)
        }
        return arahanSekarang?.let {
            susunInstruksi(it.jenis, it.namaJalan, jarakKeArahan)
        }
    }

    /** "350 m" sisa perjalanan. */
    fun sisaJarakTeks(): String = formatJarakNavigasi(jarakSisaMeter())

    /** "12 mnt" sisa waktu. */
    fun sisaWaktuTeks(): String =
        formatDurasiNavigasi(kemajuan?.sisaDetik ?: rute?.durasiDetik ?: 0.0)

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

    /** "14:35" — perkiraan jam sampai tujuan menurut durasi mesin rute. */
    fun perkiraanTiba(): String {
        val detik = kemajuan?.sisaDetik?.takeIf { it > 0.0 } ?: rute?.durasiDetik ?: 0.0
        if (detik <= 0.0) return "—"
        return formatJamTiba(detik)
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
