package org.umn.yumi.data.repository

/**
 * Membaca id resto dari tautan share.
 *
 *   yumi://resto/12            -> host = "resto", segmen = ["12"]
 *   https://yumi.app/resto/12  -> host = "yumi.app", segmen = ["resto", "12"]
 *
 * Dipisah dari MainActivity supaya bisa diuji tanpa emulator.
 */
object TautanResto {

    fun idDari(host: String?, segmen: List<String>): Int? = when {
        host == "resto" -> segmen.firstOrNull()?.toIntOrNull()
        segmen.size >= 2 && segmen[0] == "resto" -> segmen[1].toIntOrNull()
        else -> null
    }
}
