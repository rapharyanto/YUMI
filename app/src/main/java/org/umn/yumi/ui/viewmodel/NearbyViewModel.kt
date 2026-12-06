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

    /** Muat awal / tombol coba lagi: tampilkan loading, lalu urutkan dari jarak terdekat. */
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
     * Pull-to-refresh: ambil ulang katalog tanpa mengosongkan layar,
     * tetap diurutkan dari jarak terdekat ke lokasi user.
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

    /** Daftar dasar dari database atau fallback offline. */
    private fun dasar(): List<Restaurant> = when (val s = uiState) {
        is NearbyUiState.Success -> s.restos
        is NearbyUiState.Error -> s.fallback
        else -> emptyList()
    }

    /** Daftar yang ditampilkan layar: disaring chip lalu diurutkan dari KM paling dekat. */
    fun daftarTampil(): List<Restaurant> =
        urutkanTerdekat(filter.saring(dasar()), userLat, userLng)

    /** Dipanggil layar setelah GPS berhasil dibaca. */
    fun updateUserLocation(lat: Double, lng: Double) {
        userLat = lat
        userLng = lng
        dariGps = true
    }

    /** Urutan jarak terdekat dari posisi user saat ini. */
    fun sortedByDistance(): List<Restaurant> = daftarTampil()

    companion object {
        fun urutkanTerdekat(
            restos: List<Restaurant>,
            userLat: Double,
            userLng: Double,
        ): List<Restaurant> = restos.sortedWith(
            compareBy<Restaurant> { r ->
                val lat = r.lat
                val lng = r.lng
                if (lat == null || lng == null) Double.MAX_VALUE
                else haversineKm(userLat, userLng, lat, lng)
            }.thenByDescending { it.rating }.thenBy { it.name }
        )
    }
}
