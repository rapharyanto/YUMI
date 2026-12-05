package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.umn.yumi.R
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.RestaurantDetails
import org.umn.yumi.data.model.jarakDari
import org.umn.yumi.data.repository.ForYouRepository
import org.umn.yumi.data.repository.RestaurantRepository
import org.umn.yumi.ui.screens.homepage.LocalRestoImages

/**
 * Tab For You: rekomendasi acak dari katalog Supabase.
 *
 * Sebelumnya memakai data statis ForYouData, sehingga isinya selalu sama.
 * Sekarang daftar diambil dari database lalu diacak setiap kali user menarik
 * layar ke bawah (refresh).
 *
 * Bentuk data tetap sama (Triple + RestaurantDetails) supaya komponen kartu
 * yang sudah ada tidak perlu diubah.
 */
class ForYouViewModel : ViewModel() {

    private val repository = RestaurantRepository()
    private val forYouRepo = ForYouRepository()

    /** Ikon kategori tetap statis; yang diacak adalah daftar restonya. */
    val categories: List<Pair<String, Int>> get() = forYouRepo.categories

    var memuat by mutableStateOf(true)
        private set
    var menyegarkan by mutableStateOf(false)
        private set
    var pesanError by mutableStateOf<String?>(null)
        private set
    var daftar by mutableStateOf<List<Restaurant>>(emptyList())
        private set

    init {
        acak()
    }

    /**
     * Ambil ulang katalog lalu acak.
     * [segarkan] = true dipakai pull-to-refresh: indikator berputar tanpa
     * mengosongkan kartu yang sudah tampil.
     */
    fun acak(segarkan: Boolean = false) {
        if (segarkan) menyegarkan = true else memuat = true
        viewModelScope.launch {
            val hasil = try {
                repository.getRestaurants().also { pesanError = null }
            } catch (e: Exception) {
                pesanError = e.message ?: e.javaClass.simpleName
                repository.getFallbackRestaurants()
            }
            daftar = hasil.shuffled().take(JUMLAH)
            memuat = false
            menyegarkan = false
        }
    }

    // ---------- Pemetaan ke bentuk yang dipakai komponen kartu ----------

    val forYouList: List<Triple<Int, String, String>>
        get() = daftar.map { r ->
            Triple(gambarUntuk(r), r.name, subjudul(r))
        }

    val forYouDetailsList: List<RestaurantDetails>
        get() = daftar.map { r ->
            RestaurantDetails(
                price = r.priceText,
                hours = r.openingHours,
                location = r.address ?: r.location,
                distance = r.jarakDari(),
                rating = r.ratingText,
                viewers = r.viewersText,
                tags = label(r),
            )
        }

    /**
     * `image_url` di database masih NULL untuk semua baris, jadi foto memakai
     * drawable lokal. Kalau nanti bucket Storage terisi, cukup ubah fungsi ini
     * untuk memakai URL.
     */
    private fun gambarUntuk(r: Restaurant): Int =
        r.localImageRes
            ?: LocalRestoImages.forName(r.name)
            ?: when (r.category) {
                "Kafe" -> R.drawable.kopi_nako_food
                "Cepat Saji" -> R.drawable.bakso_food
                else -> R.drawable.nasi_padang
            }

    private fun subjudul(r: Restaurant): String {
        if (r.tags.isEmpty()) return r.category
        val tag = r.tags.take(2).joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }
        return "${r.category} \u2022 $tag"
    }

    private fun label(r: Restaurant): List<String> {
        val hasil = mutableListOf<String>()
        if (r.isHalal) hasil += "Halal"
        hasil += r.tags.take(3).map { it.replaceFirstChar { c -> c.uppercase() } }
        if (hasil.isEmpty()) hasil += r.category
        return hasil
    }

    private companion object {
        const val JUMLAH = 8
    }
}
