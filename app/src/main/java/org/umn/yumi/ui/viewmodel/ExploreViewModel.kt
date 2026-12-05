package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.repository.PencarianResto
import org.umn.yumi.data.repository.RestaurantRepository

/**
 * Halaman Jelajah.
 *
 * Dulu memakai `ExploreData` (review karangan). Sekarang menampilkan seluruh
 * resto yang ada di tabel `restaurants`, dan pencariannya menyaring katalog
 * penuh itu — bukan data contoh.
 */
class ExploreViewModel : ViewModel() {

    private val repository = RestaurantRepository()

    var query by mutableStateOf("")
        private set

    var memuat by mutableStateOf(true)
        private set
    var menyegarkan by mutableStateOf(false)
        private set
    var daftar by mutableStateOf<List<Restaurant>>(emptyList())
        private set
    var galat by mutableStateOf<String?>(null)
        private set

    init {
        muat()
    }

    fun ubahQuery(teks: String) {
        query = teks
    }

    fun kosongkanQuery() {
        query = ""
    }

    fun muat(segarkan: Boolean = false) {
        if (segarkan) menyegarkan = true else memuat = true
        viewModelScope.launch {
            daftar = try {
                repository.getRestaurants().also { galat = null }
            } catch (e: Exception) {
                galat = e.message ?: e.javaClass.simpleName
                repository.getFallbackRestaurants()
            }
            memuat = false
            menyegarkan = false
        }
    }

    /** Semua resto yang cocok dengan kata kunci di kolom mana pun. */
    val tersaring: List<Restaurant>
        get() = PencarianResto.saring(daftar, query)
}
