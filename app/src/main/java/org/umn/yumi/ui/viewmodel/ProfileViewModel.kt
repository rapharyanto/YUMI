package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.Notif
import org.umn.yumi.data.model.Pencapaian
import org.umn.yumi.data.model.ProfilUser
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.Ulasan
import org.umn.yumi.data.repository.ProfileRepository
import org.umn.yumi.data.repository.ProfilRepository
import org.umn.yumi.data.repository.RestaurantRepository
import org.umn.yumi.data.repository.SesiUser
import org.umn.yumi.data.repository.SinkronProfil
import org.umn.yumi.data.repository.Tersimpan
import org.umn.yumi.data.repository.UlasanRepository

/**
 * Halaman Profil.
 *
 * Sumber data:
 *  - username & foto  -> tabel `profiles`
 *  - Tersimpan        -> tabel `bookmarks` (lewat Tersimpan)
 *  - Riwayat Kunjungan-> tabel `reviews` milik user ini
 *
 * Tidak ada lagi data contoh. Akun baru otomatis kosong.
 */
class ProfileViewModel : ViewModel() {

    private val repository = ProfileRepository()
    private val restoRepository = RestaurantRepository()
    private val profilRepository = ProfilRepository()
    private val ulasanRepository = UlasanRepository()

    var tabAktif by mutableStateOf(0)
    var filterAktif by mutableStateOf(0)
    var tampilPencapaian by mutableStateOf(false)
    var tampilNotif by mutableStateOf(false)
    var tampilSetelan by mutableStateOf(false)
    var adaNotifBaru by mutableStateOf(true)
    var notifAktif by mutableStateOf(true)
    var lokasiOtomatis by mutableStateOf(true)
    var profilPublik by mutableStateOf(true)

    var daftarTersimpan by mutableStateOf<List<Restaurant>>(emptyList())
        private set
    var memuatTersimpan by mutableStateOf(true)
        private set
    var pesanGalat by mutableStateOf<String?>(null)
        private set

    // ---------- Profil ----------
    var usernameTeks by mutableStateOf(SesiUser.username)
        private set
    var avatarBase64 by mutableStateOf<String?>(SesiUser.avatarBase64)
        private set
    var emailTeks by mutableStateOf(SesiUser.email)
        private set
    var menyimpanProfil by mutableStateOf(false)
        private set
    var pesanProfil by mutableStateOf<String?>(null)
        private set

    // ---------- Riwayat = ulasan user ----------
    var ulasanSaya by mutableStateOf<List<Ulasan>>(emptyList())
        private set
    var memuatRiwayat by mutableStateOf(true)
        private set

    /** id resto -> nama, supaya riwayat menampilkan nama bukan angka id. */
    var namaResto by mutableStateOf<Map<Int, String>>(emptyMap())
        private set

    val daftarPencapaian: List<Pencapaian> get() = repository.daftarPencapaian
    val daftarNotif: List<Notif> get() = repository.daftarNotif

    init {
        muatSemua()
    }

    fun muatSemua() {
        muatProfil()
        muatTersimpan()
        muatRiwayat()
    }

    fun muatProfil() {
        viewModelScope.launch {
            try {
                val uid = SesiUser.id
                val baris = profilRepository.ambil(uid)
                if (baris != null) {
                    terapkanProfil(baris)
                } else {
                    // Belum ada baris: buat dengan username default (email).
                    profilRepository.pastikan(uid, SesiUser.username, SesiUser.email)
                    usernameTeks = SesiUser.username
                    emailTeks = SesiUser.email
                }
            } catch (e: Exception) {
                // Tabel belum dibuat / offline: tetap tampilkan data sesi.
                usernameTeks = SesiUser.username
                emailTeks = SesiUser.email
            }
        }
    }

    private fun terapkanProfil(baris: ProfilUser) {
        usernameTeks = baris.username
        emailTeks = baris.email ?: SesiUser.email
        avatarBase64 = baris.avatarBase64
        SesiUser.perbaruiProfil(baris.username, baris.avatarBase64)
    }

    /** Ganti username (dan foto sekaligus kalau ada perubahan). */
    fun simpanProfil(namaBaru: String, fotoBase64: String?) {
        val nama = namaBaru.trim()
        if (nama.isEmpty() || menyimpanProfil) return
        menyimpanProfil = true
        pesanProfil = null
        viewModelScope.launch {
            try {
                val uid = SesiUser.id
                val email = SesiUser.email
                profilRepository.pastikan(uid, nama, email)
                profilRepository.simpan(
                    org.umn.yumi.data.model.ProfilSimpan(uid, nama, email, fotoBase64)
                )
                usernameTeks = nama
                avatarBase64 = fotoBase64
                SesiUser.perbaruiProfil(nama, fotoBase64)
                pesanProfil = "Profil tersimpan."
            } catch (e: Exception) {
                pesanProfil = "Gagal menyimpan: ${e.message ?: e.javaClass.simpleName}"
            } finally {
                menyimpanProfil = false
            }
        }
    }

    fun gantiFoto(base64: String?) {
        simpanProfil(usernameTeks, base64)
    }

    fun muatTersimpan() {
        viewModelScope.launch {
            memuatTersimpan = true
            val ids = Tersimpan.id.toList()
            daftarTersimpan = try {
                ids.mapNotNull { restoRepository.getRestaurantById(it) }
                    .also { pesanGalat = null }
            } catch (e: Exception) {
                pesanGalat = e.message ?: e.javaClass.simpleName
                emptyList()
            }
            memuatTersimpan = false
        }
    }

    /** Riwayat kunjungan = ulasan yang pernah ditulis user ini. */
    fun muatRiwayat() {
        viewModelScope.launch {
            memuatRiwayat = true
            namaResto = try {
                restoRepository.getRestaurants().associate { it.id to it.name }
            } catch (e: Exception) {
                namaResto
            }
            ulasanSaya = try {
                ulasanRepository.untukUser(SesiUser.id)
            } catch (e: Exception) {
                emptyList()
            }
            memuatRiwayat = false
        }
    }

    fun hapusTersimpan(restoId: Int) {
        Tersimpan.hapus(restoId)
        daftarTersimpan = daftarTersimpan.filterNot { it.id == restoId }
    }

    // ---------- Filter tab Tersimpan ----------
    val namaFilter: List<String> = listOf("Semua", "Kopi & Kafe", "Makanan")

    val tersimpanTampil: List<Restaurant>
        get() = when (filterAktif) {
            1 -> daftarTersimpan.filter { ituKafe(it) }
            2 -> daftarTersimpan.filterNot { ituKafe(it) }
            else -> daftarTersimpan
        }

    val jumlahFilter: List<Int>
        get() = listOf(
            daftarTersimpan.size,
            daftarTersimpan.count { ituKafe(it) },
            daftarTersimpan.count { !ituKafe(it) },
        )

    private fun ituKafe(r: Restaurant): Boolean {
        val teks = "${r.category} ${r.tags.joinToString(" ")}".lowercase()
        return teks.contains("kopi") || teks.contains("kafe") || teks.contains("cafe")
    }
}
