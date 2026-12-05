package org.umn.yumi.data.repository

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import java.util.UUID

/**
 * Identitas user yang sedang memakai aplikasi.
 *
 * Login tetap memakai Firebase Auth. Firebase UID dipakai sebagai kunci tabel
 * `profiles` dan `bookmarks` di Supabase, sehingga setiap user punya profil
 * dan daftar simpanannya sendiri.
 *
 * Kalau user masuk sebagai tamu (tanpa akun), dibuat id perangkat
 * "tamu-xxxxxxxx" yang disimpan di SharedPreferences agar tetap konsisten.
 */
object SesiUser {

    var id by mutableStateOf("tamu-lokal")
        private set
    var username by mutableStateOf("Tamu")
        private set
    var email by mutableStateOf<String?>(null)
        private set
    var fotoUrl by mutableStateOf<String?>(null)
        private set
    var avatarBase64 by mutableStateOf<String?>(null)
        private set

    private var sudahMulai = false

    /** Dipanggil di MainActivity.onCreate dan setiap kali selesai login. */
    fun segarkan(context: Context) {
        val user = try {
            FirebaseAuth.getInstance().currentUser
        } catch (e: Exception) {
            null
        }

        if (user != null) {
            id = user.uid
            email = user.email
            fotoUrl = user.photoUrl?.toString()
            // Username default = bagian depan email (permintaan user).
            username = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Pengguna YUMI"
        } else {
            val prefs = context.applicationContext
                .getSharedPreferences("yumi_tamu", Context.MODE_PRIVATE)
            var idTamu = prefs.getString("id", null)
            if (idTamu.isNullOrBlank()) {
                idTamu = "tamu-" + UUID.randomUUID().toString().take(8)
                prefs.edit().putString("id", idTamu).apply()
            }
            id = idTamu
            username = "Tamu"
            email = null
            fotoUrl = null
        }
        sudahMulai = true
    }

    /** Dipakai setelah user mengganti username / foto di halaman profil. */
    fun perbaruiProfil(namaBaru: String?, avatarBaru: String?) {
        if (!namaBaru.isNullOrBlank()) username = namaBaru
        avatarBase64 = avatarBaru
    }

    fun sudahSiap(): Boolean = sudahMulai
}
