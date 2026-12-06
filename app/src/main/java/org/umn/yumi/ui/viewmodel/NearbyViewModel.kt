package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.FilterNearby
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.RentangHarga
import org.umn.yumi.data.model.ReferensiLokasi
import org.umn.yumi.data.model.haversineKm
import org.umn.yumi.data.repository.RestaurantRepository

sealed interface NearbyUiState {
    data object Loading : NearbyUiState
    data class Success(val restos: List<Restaurant>) : NearbyUiState
    data class Error(val message: String, val fallback: List<Restaurant>) : NearbyUiState
}

class NearbyViewModel : ViewModel() {

    private val repository = RestaurantRepository()

    var uiState by mutableStateOf<NearbyUiState>(NearbyUiState.Loading)
        private set

    /** true selama pull-to-refresh berjalan; kartu lama tetap tampil. */
    var menyegarkan by mutableStateOf(false)
        private set

    // ---------- Filter chip (logika di FilterNearby, bisa diuji) ----------
    var filter by mutableStateOf(FilterNearby())
        private set

    val bukaSekarang: Boolean get() = filter.bukaSekarang
    val ratingTinggi: Boolean get() = filter.ratingTinggi
    val hanyaHalal: Boolean get() = filter.hanyaHalal
    val rentangHarga: RentangHarga get() = filter.rentangHarga
    val adaFilterAktif: Boolean get() = filter.adaYangAktif

    fun toggleBukaSekarang() { filter = filter.copy(bukaSekarang = !filter.bukaSekarang) }
    fun toggleRatingTinggi() { filter = filter.copy(ratingTinggi = !filter.ratingTinggi) }
    fun toggleHalal() { filter = filter.copy(hanyaHalal = !filter.hanyaHalal) }
    fun pilihRentangHarga(rentang: RentangHarga) { filter = filter.copy(rentangHarga = rentang) }
    fun resetFilter() { filter = FilterNearby() }

    // Posisi user dari GPS. Default UMN, supaya tetap ada acuan saat izin belum diberikan.
    var userLat by mutableStateOf(ReferensiLokasi.LAT)
        private set
    var userLng by mutableStateOf(ReferensiLokasi.LNG)
        private set
    var dariGps by mutableStateOf(false)
        private set

    init {
        refresh()
    }

    /**
     * Muat awal / tombol coba lagi.
     *
     * Daftar TIDAK diacak: tab Nearby selalu tampil urut jarak, jadi urutan
     * acak hanya akan langsung ditimpa pengurutan di [daftarTampil].
     */
    fun refresh() {
        uiState = NearbyUiState.Loading
        viewModelScope.launch {
            uiState = try {
                NearbyUiState.Success(repository.getRestaurants())
            } catch (e: Exception) {
                NearbyUiState.Error(
                    message = e.message ?: e.javaClass.simpleName,
                    fallback = repository.getFallbackRestaurants(),
                )
            }
        }
    }

    /**
     * Pull-to-refresh: ambil ulang katalog lalu urutkan lagi menurut jarak.
     * Tanpa ini, resto baru yang masuk database tidak pernah muncul sampai
     * aplikasi dibuka ulang.
     */
    fun segarkan() {
        if (menyegarkan) return
        menyegarkan = true
        viewModelScope.launch {
            try {
                uiState = NearbyUiState.Success(repository.getRestaurants())
            } catch (e: Exception) {
                uiState = NearbyUiState.Error(
                    message = e.message ?: e.javaClass.simpleName,
                    fallback = repository.getFallbackRestaurants(),
                )
            } finally {
                menyegarkan = false
            }
        }
    }

    /** Daftar dasar apa adanya dari database (atau data cadangan offline). */
    private fun dasar(): List<Restaurant> = when (val s = uiState) {
        is NearbyUiState.Success -> s.restos
        is NearbyUiState.Error -> s.fallback
        else -> emptyList()
    }

    /**
     * Daftar yang ditampilkan layar: difilter chip, lalu diurutkan dari yang
     * PALING DEKAT ke paling jauh menurut posisi user sekarang.
     *
     * Pengurutan dilakukan di sini (bukan di layar) karena butuh `userLat`/
     * `userLng` yang keduanya state ViewModel — begitu GPS memberi posisi
     * baru, Compose otomatis menghitung ulang urutannya.
     *
     * Resto tanpa koordinat ditaruh paling belakang, bukan dibuang: semua
     * resto di database tetap harus tampil.
     */
    fun daftarTampil(): List<Restaurant> =
        filter.saring(dasar()).sortedBy { jarakKe(it) }

    /** Jarak user -> resto dalam km. Tanpa koordinat = paling jauh. */
    private fun jarakKe(r: Restaurant): Double {
        val lat = r.lat ?: return Double.MAX_VALUE
        val lng = r.lng ?: return Double.MAX_VALUE
        return haversineKm(userLat, userLng, lat, lng)
    }

    /** Dipanggil layar setelah GPS berhasil dibaca. */
    fun updateUserLocation(lat: Double, lng: Double) {
        userLat = lat
        userLng = lng
        dariGps = true
    }
}
