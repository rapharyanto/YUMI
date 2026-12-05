package org.umn.yumi.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.umn.yumi.data.model.ProfilSimpan

/**
 * Menyamakan profil user dengan tabel `profiles` saat aplikasi dibuka.
 *
 * - Kalau baris profil belum ada: dibuat dengan username default (bagian
 *   depan email, atau "Tamu" untuk mode tamu).
 * - Kalau sudah ada: username & foto dari database dipakai, sehingga
 *   perubahan di HP lain ikut terbawa.
 */
object SinkronProfil {

    private val repo = ProfilRepository()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var pesanGalat: String? = null
        private set

    fun mulai() {
        scope.launch {
            try {
                val uid = SesiUser.id
                val nama = SesiUser.username
                val email = SesiUser.email
                val baris = repo.ambil(uid)
                if (baris == null) {
                    repo.simpan(ProfilSimpan(uid, nama, email, null))
                } else {
                    withContext(Dispatchers.Main) {
                        SesiUser.perbaruiProfil(baris.username, baris.avatarBase64)
                    }
                }
                pesanGalat = null
            } catch (e: Exception) {
                pesanGalat = e.message ?: e.javaClass.simpleName
            }
        }
    }

    /** Simpan perubahan username / foto dari halaman profil. */
    fun simpanProfil(username: String, avatarBase64: String?) {
        val uid = SesiUser.id
        val email = SesiUser.email
        scope.launch {
            try {
                repo.pastikan(uid, username, email)
                repo.simpan(ProfilSimpan(uid, username, email, avatarBase64))
                withContext(Dispatchers.Main) {
                    SesiUser.perbaruiProfil(username, avatarBase64)
                }
            } catch (e: Exception) {
                pesanGalat = e.message ?: e.javaClass.simpleName
            }
        }
    }
}
