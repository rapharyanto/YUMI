package org.umn.yumi.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import org.umn.yumi.data.auth.GoogleAuthClient

/** Satu-satunya tempat logika Firebase Authentication berada. */
class AuthRepository {

    private val auth = FirebaseAuth.getInstance()

    fun signInWithEmail(
        email: String,
        password: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                onFailure(exception.localizedMessage ?: "Gagal masuk. Periksa kembali akun Anda.")
            }
    }

    fun createAccount(
        email: String,
        password: String,
        displayName: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
        onProfileError: () -> Unit,
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(displayName)
                    .build()

                user?.updateProfile(profileUpdates)?.addOnCompleteListener { task ->
                    if (task.isSuccessful) onSuccess() else onProfileError()
                }
            }
            .addOnFailureListener { e ->
                onFailure(e.localizedMessage ?: "Pendaftaran gagal.")
            }
    }

    fun sendPasswordReset(
        email: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception ->
                onFailure(exception.localizedMessage ?: "Gagal mengirim email reset password.")
            }
    }

    suspend fun signInWithGoogle(context: Context, webClientId: String): Result<Boolean> =
        GoogleAuthClient(context).signInWithGoogle(webClientId)

    /**
     * Keluar dari akun: hapus sesi Firebase yang tersimpan di perangkat ini.
     *
     * Hanya sesi lokal yang dihapus — data user di tabel `profiles` dan
     * `bookmarks` tetap utuh, jadi saat login lagi semua tersimpan kembali.
     */
    fun signOut() {
        try {
            auth.signOut()
        } catch (e: Exception) {
            // Kalau Firebase belum siap, biarkan: SesiUser akan jatuh ke mode tamu.
        }
    }
}
