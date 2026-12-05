package org.umn.yumi.data.repository

import org.umn.yumi.data.model.PesanChat

/**
 * Penyimpan riwayat percakapan Voice AI.
 *
 * Kenapa `object` dan bukan state di ViewModel: ViewModel di dalam NavHost
 * dibuat ulang setiap kali user berpindah rute lalu kembali. Dengan penyimpan
 * di level aplikasi, riwayat percakapan tetap utuh selama proses aplikasi hidup,
 * sehingga user bisa scroll ke atas dan membaca percakapan dari awal.
 */
object RiwayatChat {

    private val daftar = mutableListOf<PesanChat>()
    private var urutan = 0L

    fun semua(): List<PesanChat> = daftar.toList()

    fun tambah(dariUser: Boolean, teks: String, galat: Boolean = false): PesanChat {
        val pesan = PesanChat(id = ++urutan, dariUser = dariUser, teks = teks, galat = galat)
        daftar += pesan
        return pesan
    }

    fun kosongkan() {
        daftar.clear()
    }
}
