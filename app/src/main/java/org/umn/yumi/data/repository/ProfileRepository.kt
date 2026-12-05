package org.umn.yumi.data.repository

import org.umn.yumi.data.local.ProfileData
import org.umn.yumi.data.model.Notif
import org.umn.yumi.data.model.Pencapaian

class ProfileRepository {
    val daftarPencapaian: List<Pencapaian> get() = ProfileData.daftarPencapaian
    val daftarNotif: List<Notif> get() = ProfileData.daftarNotif
}
