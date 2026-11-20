package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.yumi.data.model.Kategori
import org.umn.yumi.data.model.Kunjungan
import org.umn.yumi.data.model.Notif
import org.umn.yumi.data.model.Pencapaian
import org.umn.yumi.data.model.Resto
import org.umn.yumi.data.repository.ProfileRepository

class ProfileViewModel : ViewModel() {

    private val repository = ProfileRepository()

    var tabAktif by mutableStateOf(0)
    var filterAktif by mutableStateOf(0)
    var tampilPencapaian by mutableStateOf(false)
    var tampilNotif by mutableStateOf(false)
    var tampilSetelan by mutableStateOf(false)
    var adaNotifBaru by mutableStateOf(true)
    var notifAktif by mutableStateOf(true)
    var lokasiOtomatis by mutableStateOf(true)
    var profilPublik by mutableStateOf(true)

    val daftarTersimpan: List<Resto> get() = repository.daftarTersimpan
    val daftarRiwayat: List<Kunjungan> get() = repository.daftarRiwayat
    val namaFilter: List<String> get() = repository.namaFilter
    val daftarPencapaian: List<Pencapaian> get() = repository.daftarPencapaian
    val daftarNotif: List<Notif> get() = repository.daftarNotif

    val tersimpanTampil: List<Resto>
        get() = when (filterAktif) {
            1 -> daftarTersimpan.filter { it.kategori == Kategori.KOPI_WFH }
            2 -> daftarTersimpan.filter { it.kategori == Kategori.MAKAN_MALAM }
            else -> daftarTersimpan
        }

    val jumlahFilter: List<Int>
        get() = listOf(
            daftarTersimpan.size,
            daftarTersimpan.count { it.kategori == Kategori.KOPI_WFH },
            daftarTersimpan.count { it.kategori == Kategori.MAKAN_MALAM }
        )
}
