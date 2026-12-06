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
import org.umn.yumi.data.model.TagResto
import org.umn.yumi.data.model.jarakDari
import org.umn.yumi.data.repository.RestaurantRepository
import org.umn.yumi.ui.screens.homepage.LocalRestoImages

/** Satu kartu siap render di tab For You. */
data class KartuForYou(
    val resto: Restaurant,
    val gambar: Int,
    val judul: String,
    val subjudul: String,
    val detail: RestaurantDetails,
)

/**
 * Tab For You: rekomendasi ACak dari katalog Supabase, tanpa batas bawah.
 *
 * Alurnya:
 * 1. [acak] mengambil SELURUH katalog dari database (bukan 8 teratas), lalu
 *    mengacaknya — jadi semua resto kebagian tampil.
 * 2. Saat user menggulir sampai kartu terakhir, layar memanggil
 *    [tambahPutaran] yang menambahkan satu putaran acak lagi di bawahnya,
 *    sehingga daftar tidak pernah habis (infinite scroll).
 * 3. Tarik layar ke bawah memulai ulang dari putaran pertama dengan urutan
 *    acak yang baru.
 *
 * Putaran berikutnya sengaja mengacak ulang SELURUH katalog, bukan menyalin
 * urutan sebelumnya: kalau disalin, user melihat pola yang sama persis setiap
 * kali mengulang dan ilusi "rekomendasi" langsung hilang.
 */
class ForYouViewModel : ViewModel() {

    private val repository = RestaurantRepository()

    var memuat by mutableStateOf(true)
        private set
    var menyegarkan by mutableStateOf(false)
        private set
    var pesanError by mutableStateOf<String?>(null)
        private set

    /** Katalog penuh dari database — sumber semua putaran. */
    var katalog by mutableStateOf<List<Restaurant>>(emptyList())
        private set

    /** Kartu yang sedang tampil. Bertambah tiap kali user menyentuh dasar layar. */
    var kartu by mutableStateOf<List<KartuForYou>>(emptyList())
        private set

    init {
        acak()
    }

    /**
     * Ambil ulang katalog lalu mulai dari putaran pertama.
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
            katalog = hasil
            kartu = hasil.shuffled().map(::keKartu)
            memuat = false
            menyegarkan = false
        }
    }

    /**
     * Tambah satu putaran acak lagi di bawah daftar (infinite scroll).
     *
     * Sengaja sinkron dan murah (satu putaran = 64 kartu) supaya bisa
     * dipanggil langsung dari `LaunchedEffect` tanpa coroutine tambahan.
     * Dibatasi [BATAS_KARTU] supaya daftar tidak tumbuh tanpa henti kalau
     * layar dibiarkan terbuka berjam-jam — batas ini jauh di atas jumlah
     * kartu yang mungkin digulir manusia.
     */
    fun tambahPutaran() {
        if (!masihBisaMenambah) return
        kartu = kartu + katalog.shuffled().map(::keKartu)
    }

    /** True kalau masih ada putaran berikutnya yang boleh ditambahkan. */
    val masihBisaMenambah: Boolean
        get() = katalog.isNotEmpty() && kartu.size < BATAS_KARTU

    // ---------- Pemetaan baris database -> kartu ----------

    private fun keKartu(r: Restaurant) = KartuForYou(
        resto = r,
        gambar = gambarUntuk(r),
        judul = r.name,
        subjudul = TagResto.subjudul(r.tags, r.category),
        detail = RestaurantDetails(
            price = r.priceText,
            hours = r.openingHours,
            location = r.address ?: r.location,
            distance = r.jarakDari(),
            rating = r.ratingText,
            viewers = r.viewersText,
            tags = r.tags,
        ),
    )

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

    private companion object {
        /** 40 putaran x 64 resto — praktis tak terbatas, tapi memori aman. */
        const val BATAS_KARTU = 2_560
    }
}
