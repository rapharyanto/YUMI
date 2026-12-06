package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.FilterNearby
import org.umn.yumi.data.model.ReferensiLokasi
import org.umn.yumi.data.model.RentangHarga
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.repository.RestaurantRepository

sealed interface PetaUiState {
    data object Loading : PetaUiState
    data class Success(val restos: List<Restaurant>) : PetaUiState
    data class Error(val message: String, val fallback: List<Restaurant>) : PetaUiState
}

/**
 * ViewModel halaman Peta (fase default).
 *
 * Semua pin di peta berasal dari tabel `restaurants` di Supabase. Chip filter
 * memakai [FilterNearby] yang sama dengan halaman Nearby, jadi aturan
 * penyaringannya persis sama dan sudah diuji (`FilterNearbyTest`):
 *
 *  - "Buka Sekarang" -> `opening_hours` dibandingkan jam sekarang
 *  - "Rating 4.5+"   -> kolom `rating`
 *  - "Halal"         -> kolom `is_halal`
 *  - "Harga"         -> kolom `price_min`
 *
 * Tidak ada chip yang aktif = SEMUA resto di database tampil di peta.
 */
class PetaViewModel : ViewModel() {

    private val repository = RestaurantRepository()

    var uiState by mutableStateOf<PetaUiState>(PetaUiState.Loading)
        private set

    var menyegarkan by mutableStateOf(false)
        private set

    // ---------- Filter chip (logika murni di FilterNearby) ----------
    var filter by mutableStateOf(FilterNearby())
        private set

    val bukaSekarang: Boolean get() = filter.bukaSekarang
    val ratingTinggi: Boolean get() = filter.ratingTinggi
    val hanyaHalal: Boolean get() = filter.hanyaHalal
    val rentangHarga: RentangHarga get() = filter.rentangHarga
    val adaFilterAktif: Boolean get() = filter.adaYangAktif

    fun toggleBukaSekarang() {
        filter = filter.copy(bukaSekarang = !filter.bukaSekarang)
        pastikanPilihanMasihTampil()
    }

    fun toggleRatingTinggi() {
        filter = filter.copy(ratingTinggi = !filter.ratingTinggi)
        pastikanPilihanMasihTampil()
    }

    fun toggleHalal() {
        filter = filter.copy(hanyaHalal = !filter.hanyaHalal)
        pastikanPilihanMasihTampil()
    }

    fun pilihRentangHarga(rentang: RentangHarga) {
        filter = filter.copy(rentangHarga = rentang)
        pastikanPilihanMasihTampil()
    }

    fun resetFilter() {
        filter = FilterNearby()
        restoTerpilih = null
    }

    // ---------- Posisi user ----------
    var userLat by mutableStateOf(ReferensiLokasi.LAT)
        private set
    var userLng by mutableStateOf(ReferensiLokasi.LNG)
        private set
    var dariGps by mutableStateOf(false)
        private set

    /** Pin yang sedang dipilih (coral). Fase detail akan memakai ini juga. */
    var restoTerpilih by mutableStateOf<Restaurant?>(null)
        private set

    init {
        muat()
    }

    /** Muat katalog penuh dari database. */
    fun muat() {
        uiState = PetaUiState.Loading
        viewModelScope.launch {
            uiState = try {
                PetaUiState.Success(repository.getRestaurants())
            } catch (e: Exception) {
                PetaUiState.Error(
                    message = e.message ?: e.javaClass.simpleName,
                    fallback = repository.getFallbackRestaurants(),
                )
            }
        }
    }

    /** Ambil ulang tanpa mengosongkan peta (dipakai tombol coba lagi). */
    fun segarkan() {
        if (menyegarkan) return
        menyegarkan = true
        viewModelScope.launch {
            try {
                uiState = PetaUiState.Success(repository.getRestaurants())
            } catch (e: Exception) {
                uiState = PetaUiState.Error(
                    message = e.message ?: e.javaClass.simpleName,
                    fallback = repository.getFallbackRestaurants(),
                )
            } finally {
                menyegarkan = false
            }
        }
    }

    private fun dasar(): List<Restaurant> = when (val s = uiState) {
        is PetaUiState.Success -> s.restos
        is PetaUiState.Error -> s.fallback
        else -> emptyList()
    }

    /**
     * Resto yang layak dipasang pin di peta: lolos filter DAN punya koordinat.
     * Resto tanpa `lat`/`lng` tidak bisa digambar, jadi tidak dihitung.
     */
    fun daftarPeta(): List<Restaurant> =
        filter.saring(dasar()).filter { it.lat != null && it.lng != null }

    /** Jumlah seluruh resto di database (untuk teks "N resto"). */
    val jumlahSemua: Int get() = dasar().size

    val pesanGalat: String? get() = (uiState as? PetaUiState.Error)?.message

    fun updateUserLocation(lat: Double, lng: Double) {
        userLat = lat
        userLng = lng
        dariGps = true
    }

    fun pilihResto(resto: Restaurant?) {
        restoTerpilih = resto
    }

    /** Kalau filter baru menyembunyikan pin terpilih, lepaskan pilihannya. */
    private fun pastikanPilihanMasihTampil() {
        val terpilih = restoTerpilih ?: return
        if (filter.saring(dasar()).none { it.id == terpilih.id }) {
            restoTerpilih = null
        }
    }
}
