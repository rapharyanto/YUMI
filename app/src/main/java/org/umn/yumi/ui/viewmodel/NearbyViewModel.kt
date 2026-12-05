package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.Restaurant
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

    /** Dipanggil layar setelah GPS berhasil dibaca. */
    fun updateUserLocation(lat: Double, lng: Double) {
        userLat = lat
        userLng = lng
        dariGps = true
    }

    /** Daftar terurut dari terdekat berdasarkan jarak GPS (atau UMN). */
    fun sortedByDistance(): List<Restaurant> {
        val daftar = when (val s = uiState) {
            is NearbyUiState.Success -> s.restos
            is NearbyUiState.Error -> s.fallback
            else -> emptyList()
        }
        return daftar.sortedBy { r ->
            val lat = r.lat ?: return@sortedBy Double.MAX_VALUE
            val lng = r.lng ?: return@sortedBy Double.MAX_VALUE
            haversineKm(userLat, userLng, lat, lng)
        }
    }
}
