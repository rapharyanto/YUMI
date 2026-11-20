package org.umn.yumi.data.repository

import org.umn.yumi.data.local.ProfileData
import org.umn.yumi.data.model.Kunjungan
import org.umn.yumi.data.model.Notif
import org.umn.yumi.data.model.Pencapaian
import org.umn.yumi.data.model.Resto

class ProfileRepository {
    val daftarTersimpan: List<Resto> get() = ProfileData.daftarTersimpan
    val daftarRiwayat: List<Kunjungan> get() = ProfileData.daftarRiwayat
    val namaFilter: List<String> get() = ProfileData.namaFilter
    val daftarPencapaian: List<Pencapaian> get() = ProfileData.daftarPencapaian
    val daftarNotif: List<Notif> get() = ProfileData.daftarNotif
}
