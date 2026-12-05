package org.umn.yumi.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import org.umn.yumi.data.SupabaseProvider
import org.umn.yumi.data.model.ProfilSimpan
import org.umn.yumi.data.model.ProfilUser

/** Baca/tulis tabel `profiles` di Supabase. */
class ProfilRepository {

    private val client: SupabaseClient
        get() = SupabaseProvider.client

    suspend fun ambil(userId: String): ProfilUser? =
        client.from(TABLE).select {
            filter { eq("id", userId) }
            limit(1)
        }.decodeSingleOrNull<ProfilUser>()

    /** Buat baris profil kalau user ini belum punya (wajib sebelum insert bookmark). */
    suspend fun pastikan(id: String, username: String, email: String?) {
        if (ambil(id) == null) simpan(ProfilSimpan(id, username, email, null))
    }

    /** Simpan (insert kalau belum ada, update kalau sudah). */
    suspend fun simpan(data: ProfilSimpan) {
        val sudahAda = ambil(data.id) != null
        if (sudahAda) {
            client.from(TABLE).update(data) {
                filter { eq("id", data.id) }
            }
        } else {
            client.from(TABLE).insert(data)
        }
    }

    private companion object {
        const val TABLE = "profiles"
    }
}
