package org.umn.yumi.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Daftar resto yang disimpan (bookmark) user.
 *
 * Dua lapis:
 *  1. SharedPreferences  -> tampil instan, tetap jalan saat offline
 *  2. tabel `bookmarks`  -> sumber kebenaran per user (bertahan ganti HP)
 *
 * Saat aplikasi dibuka, daftar lokal langsung dipakai lalu disamakan dengan
 * isi database. Setiap tap bookmark ditulis ke keduanya.
 */
object Tersimpan {

    private const val NAMA_PREFS = "yumi_tersimpan"
    private const val KUNCI = "id_resto"

    private var prefs: SharedPreferences? = null
    private val _id = mutableStateListOf<Int>()

    private val bookmarkRepo = BookmarkRepository()
    private val profilRepo = ProfilRepository()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** true kalau terakhir kali sinkron ke database berhasil. */
    var tersinkron by mutableStateOf(false)
        private set

    val id: List<Int> get() = _id
    val jumlah: Int get() = _id.size

    fun mulai(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(NAMA_PREFS, Context.MODE_PRIVATE)
        prefs = p
        val teks = p.getString(KUNCI, "").orEmpty()
        _id.clear()
        _id.addAll(teks.split(",").mapNotNull { it.trim().toIntOrNull() })
        sinkronkan()
    }

    /**
     * Samakan daftar lokal dengan tabel `bookmarks` milik user ini.
     * Kalau tabel belum dibuat / offline, daftar lokal tetap dipakai.
     */
    fun sinkronkan() {
        val uid = SesiUser.id
        scope.launch {
            try {
                val dariDb = bookmarkRepo.idUser(uid)
                withContext(Dispatchers.Main) {
                    _id.clear()
                    _id.addAll(dariDb)
                    simpanLokal()
                }
                tersinkron = true
            } catch (e: Exception) {
                tersinkron = false
            }
        }
    }

    fun berisi(restoId: Int): Boolean = _id.contains(restoId)

    /** Simpan kalau belum ada, hapus kalau sudah ada. Hasil: true = tersimpan. */
    fun alihkan(restoId: Int): Boolean {
        val jadiTersimpan = if (_id.remove(restoId)) {
            false
        } else {
            _id.add(0, restoId)
            true
        }
        simpanLokal()

        val uid = SesiUser.id
        val nama = SesiUser.username
        val email = SesiUser.email
        scope.launch {
            try {
                profilRepo.pastikan(uid, nama, email)
                if (jadiTersimpan) {
                    bookmarkRepo.tambah(uid, restoId)
                } else {
                    bookmarkRepo.hapus(uid, restoId)
                }
                tersinkron = true
            } catch (e: Exception) {
                tersinkron = false
            }
        }
        return jadiTersimpan
    }

    fun hapus(restoId: Int) {
        if (_id.remove(restoId)) {
            simpanLokal()
            val uid = SesiUser.id
            scope.launch {
                try {
                    bookmarkRepo.hapus(uid, restoId)
                } catch (e: Exception) {
                    // biarkan lokal sebagai cadangan
                }
            }
        }
    }

    fun kosongkan() {
        _id.clear()
        simpanLokal()
    }

    private fun simpanLokal() {
        prefs?.edit()?.putString(KUNCI, _id.joinToString(","))?.apply()
    }
}
