package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.repository.RestaurantRepository

/**
 * State layar Nearby.
 *
 * Error tetap membawa `fallback` supaya presentasi tidak mati
 * kalau wifi kampus jelek atau Supabase belum dikonfigurasi.
 */
sealed interface NearbyUiState {
    data object Loading : NearbyUiState
    data class Success(val restos: List<Restaurant>) : NearbyUiState
    data class Error(val message: String, val fallback: List<Restaurant>) : NearbyUiState
}

class NearbyViewModel : ViewModel() {

    private val repository = RestaurantRepository()

    var uiState by mutableStateOf<NearbyUiState>(NearbyUiState.Loading)
        private set

    init {
        refresh()
    }

    /** Dipanggil saat init dan saat user menekan tombol coba lagi. */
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
}
