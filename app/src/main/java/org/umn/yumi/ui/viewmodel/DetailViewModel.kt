package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.RestoDetailData
import org.umn.yumi.data.model.Ulasan
import org.umn.yumi.data.model.UlasanBaru
import org.umn.yumi.data.model.keDetail
import org.umn.yumi.data.repository.RestaurantRepository
import org.umn.yumi.data.repository.SesiUser
import org.umn.yumi.data.repository.UlasanRepository

/**
 * Halaman detail restoran.
 *
 * Data resto diambil dari tabel `restaurants`, ulasan dari tabel `reviews`.
 */
class DetailViewModel : ViewModel() {

    private val repository = RestaurantRepository()
    private val ulasanRepository = UlasanRepository()

    val tabs: List<String> = listOf("Menu Populer", "Review & Foto", "Info Lengkap")

    var selectedTab by mutableStateOf("Menu Populer")

    var memuat by mutableStateOf(true)
        private set
    var resto by mutableStateOf<RestoDetailData?>(null)
        private set
    var pesanGalat by mutableStateOf<String?>(null)
        private set

    var ulasan by mutableStateOf<List<Ulasan>>(emptyList())
        private set
    var memuatUlasan by mutableStateOf(false)
        private set
    var mengirimUlasan by mutableStateOf(false)
        private set
    var pesanUlasan by mutableStateOf<String?>(null)
        private set

    private var idTerakhir: Int? = null

    /** Dimuat sekali per id; panggil ulang hanya kalau id berubah. */
    fun muat(restoId: Int, userLat: Double, userLng: Double) {
        if (idTerakhir == restoId && resto != null) return
        idTerakhir = restoId
        memuat = true
        pesanGalat = null
        viewModelScope.launch {
            try {
                val hasil = repository.getRestaurantById(restoId)
                if (hasil == null) {
                    pesanGalat = "Restoran tidak ditemukan di database."
                } else {
                    resto = hasil.keDetail(userLat, userLng)
                    muatUlasan(restoId)
                }
            } catch (e: Exception) {
                val cadangan = repository.getFallbackRestaurants().firstOrNull { it.id == restoId }
                if (cadangan != null) {
                    resto = cadangan.keDetail(userLat, userLng)
                } else {
                    pesanGalat = e.message ?: e.javaClass.simpleName
                }
            } finally {
                memuat = false
            }
        }
    }

    fun muatUlasan(restoId: Int) {
        viewModelScope.launch {
            memuatUlasan = true
            ulasan = try {
                ulasanRepository.untukResto(restoId)
            } catch (e: Exception) {
                emptyList()
            }
            memuatUlasan = false
        }
    }

    /**
     * Kirim ulasan user untuk resto ini. Setelah berhasil, daftar ulasan
     * dimuat ulang sehingga ulasan baru langsung tampil.
     */
    fun kirimUlasan(
        restoId: Int,
        rating: Double,
        komentar: String,
        onSelesai: (Boolean) -> Unit = {},
    ) {
        val isi = komentar.trim()
        if (isi.isEmpty() || mengirimUlasan) return
        mengirimUlasan = true
        pesanUlasan = null
        viewModelScope.launch {
            try {
                ulasanRepository.kirim(
                    UlasanBaru(
                        restaurantId = restoId,
                        userId = SesiUser.id,
                        username = SesiUser.username,
                        rating = rating,
                        komentar = isi,
                    )
                )
                ulasan = ulasanRepository.untukResto(restoId)
                pesanUlasan = "Ulasan terkirim. Terima kasih!"
                onSelesai(true)
            } catch (e: Exception) {
                pesanUlasan = "Gagal mengirim ulasan: ${e.message ?: e.javaClass.simpleName}"
                onSelesai(false)
            } finally {
                mengirimUlasan = false
            }
        }
    }

    /** Rating rata-rata dari ulasan user (null kalau belum ada). */
    val rataUlasan: Double?
        get() = if (ulasan.isEmpty()) null else ulasan.sumOf { it.rating } / ulasan.size
}
