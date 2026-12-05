package org.umn.yumi.data.repository

import org.umn.yumi.data.model.Restaurant

/** Penyaring katalog untuk kotak pencarian halaman Jelajah. */
object PencarianResto {

    fun saring(daftar: List<Restaurant>, query: String): List<Restaurant> {
        val q = query.trim()
        if (q.isEmpty()) return daftar
        return daftar.filter { r ->
            r.name.contains(q, ignoreCase = true) ||
                r.category.contains(q, ignoreCase = true) ||
                r.location.contains(q, ignoreCase = true) ||
                (r.address ?: "").contains(q, ignoreCase = true) ||
                r.tags.any { it.contains(q, ignoreCase = true) }
        }
    }
}
