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

    /** Muat awal / tombol coba lagi: tampilkan loading, lalu acak hasilnya. */
    fun refresh() {
        uiState = NearbyUiState.Loading
        viewModelScope.launch {
            uiState = try {
                NearbyUiState.Success(repository.getRestaurants().shuffled())
            } catch (e: Exception) {
                NearbyUiState.Error(
                    message = e.message ?: e.javaClass.simpleName,
                    fallback = repository.getFallbackRestaurants().shuffled(),
                )
            }
        }
    }

    /**
     * Pull-to-refresh: ambil ulang lalu acak, tanpa mengosongkan layar.
     * Hasilnya berbeda setiap kali user menarik layar ke bawah.
     */
    fun segarkan() {
        if (menyegarkan) return
        menyegarkan = true
        viewModelScope.launch {
            try {
                uiState = NearbyUiState.Success(repository.getRestaurants().shuffled())
            } catch (e: Exception) {
                uiState = NearbyUiState.Error(
                    message = e.message ?: e.javaClass.simpleName,
                    fallback = repository.getFallbackRestaurants().shuffled(),
                )
            } finally {
                menyegarkan = false
            }
        }
    }

    /** Daftar dasar: sudah teracak sejak diambil. */
    private fun dasar(): List<Restaurant> = when (val s = uiState) {
        is NearbyUiState.Success -> s.restos
        is NearbyUiState.Error -> s.fallback
        else -> emptyList()
    }

    /** Daftar yang ditampilkan layar: teracak lalu difilter chip. */
    fun daftarTampil(): List<Restaurant> = filter.saring(dasar())

    /** Dipanggil layar setelah GPS berhasil dibaca. */
    fun updateUserLocation(lat: Double, lng: Double) {
        userLat = lat
        userLng = lng
        dariGps = true
    }

    /** Urutan jarak terdekat, dipakai kalau nanti butuh tampilan terurut. */
    fun sortedByDistance(): List<Restaurant> =
        daftarTampil().sortedBy { r ->
            val lat = r.lat ?: return@sortedBy Double.MAX_VALUE
            val lng = r.lng ?: return@sortedBy Double.MAX_VALUE
            haversineKm(userLat, userLng, lat, lng)
        }
}
