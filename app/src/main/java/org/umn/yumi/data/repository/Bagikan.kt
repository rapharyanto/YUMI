package org.umn.yumi.data.repository

import android.content.Context
import android.content.Intent
import org.umn.yumi.data.local.DummyRestaurants
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.RestoDetailData
import org.umn.yumi.data.model.jamBukaManusia
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Fitur bagikan (Share) untuk restoran di YUMI.
 *
 * Sebelumnya membagikan tautan `https://yumi.app/resto/<id>` yang domain-nya
 * belum aktif sehingga saat dibuka menghasilkan 404 Not Found. Sekarang teks
 * share berisi ringkasan lengkap resto + tautan Google Maps resmi yang selalu
 * bisa dibuka di WhatsApp, browser, maupun aplikasi Maps.
 */
object Bagikan {

    fun skema(restoId: Int): String = "yumi://resto/$restoId"

    /**
     * Tautan Google Maps resmi agar lokasi resto langsung terbuka tanpa 404.
     * Memakai koordinat presisi bila tersedia, atau pencarian nama + alamat.
     */
    fun tautanPeta(
        nama: String,
        alamat: String? = null,
        lat: Double? = null,
        lng: Double? = null,
    ): String {
        val query = if (lat != null && lng != null) {
            "$lat,$lng"
        } else {
            listOfNotNull(nama.takeIf { it.isNotBlank() }, alamat?.takeIf { it.isNotBlank() })
                .joinToString(", ")
                .ifBlank { "Gading Serpong" }
        }
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun teks(resto: Restaurant): String {
        val alamat = resto.address?.takeIf { it.isNotBlank() } ?: resto.location
        return formatPesan(
            nama = resto.name,
            kategori = resto.category,
            rating = resto.ratingText,
            harga = resto.priceText,
            jamBuka = jamBukaManusia(resto.openingHours),
            alamat = alamat,
            isHalal = resto.isHalal,
            telepon = resto.phone,
            lat = resto.lat,
            lng = resto.lng,
        )
    }

    fun teks(detail: RestoDetailData): String = formatPesan(
        nama = detail.name,
        kategori = detail.category,
        rating = detail.rating,
        harga = detail.priceRange,
        jamBuka = detail.openingHours,
        alamat = detail.location,
        isHalal = detail.isHalal,
        telepon = detail.phone,
        lat = detail.lat,
        lng = detail.lng,
    )

    fun teks(nama: String, restoId: Int): String {
        val cadangan = DummyRestaurants.fallback.firstOrNull { it.id == restoId }
        if (cadangan != null) return teks(cadangan)
        return buildString {
            appendLine("$nama — Rekomendasi Kuliner di YUMI")
            appendLine()
            append("Lihat lokasi di Google Maps:\n")
            append(tautanPeta(nama = nama, alamat = "Gading Serpong"))
        }
    }

    private fun formatPesan(
        nama: String,
        kategori: String,
        rating: String,
        harga: String,
        jamBuka: String,
        alamat: String,
        isHalal: Boolean,
        telepon: String?,
        lat: Double?,
        lng: Double?,
    ): String = buildString {
        appendLine("$nama — Rekomendasi Kuliner di YUMI")
        val labelHalal = if (isHalal) " | Halal" else ""
        appendLine("Rating: $rating/5 | $kategori$labelHalal")
        if (harga.isNotBlank()) appendLine("Harga: $harga")
        if (jamBuka.isNotBlank()) appendLine("Jam buka: $jamBuka")
        if (alamat.isNotBlank()) appendLine("Alamat: $alamat")
        if (!telepon.isNullOrBlank()) appendLine("Telepon: $telepon")
        appendLine()
        append("Lihat lokasi di Google Maps:\n")
        append(tautanPeta(nama = nama, alamat = alamat, lat = lat, lng = lng))
    }

    fun kirim(context: Context, resto: Restaurant) {
        kirimTeks(context, "${resto.name} — YUMI", teks(resto))
    }

    fun kirim(context: Context, detail: RestoDetailData) {
        kirimTeks(context, "${detail.name} — YUMI", teks(detail))
    }

    fun kirim(context: Context, nama: String, restoId: Int) {
        kirimTeks(context, "$nama — YUMI", teks(nama, restoId))
    }

    private fun kirimTeks(context: Context, subjek: String, isi: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subjek)
            putExtra(Intent.EXTRA_TEXT, isi)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan resto"))
    }
}
