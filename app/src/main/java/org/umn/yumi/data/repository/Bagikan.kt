package org.umn.yumi.data.repository

import android.content.Context
import android.content.Intent

/**
 * Tautan share untuk satu resto.
 *
 * Dua bentuk dipakai sekaligus:
 *  - `https://yumi.app/resto/<id>`  -> bisa diklik di WhatsApp/chat
 *  - `yumi://resto/<id>`            -> langsung membuka aplikasi YUMI
 *
 * Keduanya ditangkap intent-filter di AndroidManifest lalu diarahkan ke
 * halaman Detail Restoran (lihat MainActivity.idRestoDari).
 */
object Bagikan {

    const val HOST = "yumi.app"

    fun tautan(restoId: Int): String = "https://$HOST/resto/$restoId"

    fun skema(restoId: Int): String = "yumi://resto/$restoId"

    fun teks(nama: String, restoId: Int): String =
        "$nama — rekomendasi kuliner di YUMI\n" +
            "${tautan(restoId)}\n\n" +
            "Buka langsung di aplikasi: ${skema(restoId)}"

    fun kirim(context: Context, nama: String, restoId: Int) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$nama — YUMI")
            putExtra(Intent.EXTRA_TEXT, teks(nama, restoId))
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan resto"))
    }
}
