package org.umn.yumi.data.model

import org.umn.yumi.R
import org.umn.yumi.ui.screens.homepage.LocalRestoImages

/**
 * Mengubah satu baris tabel `restaurants` menjadi data halaman detail.
 *
 * Semua nilai berasal dari database. Jarak dihitung di Kotlin (haversine)
 * memakai posisi user, bukan dikarang atau ditebak Gemini.
 */
fun Restaurant.keDetail(userLat: Double, userLng: Double): RestoDetailData =
    RestoDetailData(
        id = id,
        name = name,
        category = category,
        image = localImageRes ?: LocalRestoImages.forName(name) ?: R.drawable.nasi_padang,
        imageUrl = imageUrl,
        location = address ?: location,
        rating = ratingText,
        priceRange = priceText,
        distance = jarakDari(userLat, userLng),
        openingHours = jamBukaManusia(openingHours),
        bukaSekarang = JamBuka.sedangBuka(openingHours),
        tags = tags,
        isHalal = isHalal,
        viewers = viewersText,
        priceMin = priceMin,
        priceMax = priceMax,
        phone = phone,
        lat = lat,
        lng = lng,
    )

private val HARI = mapOf(
    "Mo" to "Sen", "Tu" to "Sel", "We" to "Rab", "Th" to "Kam",
    "Fr" to "Jum", "Sa" to "Sab", "Su" to "Min",
)

/**
 * "Mo-Su 08:00-22:00" -> "Setiap hari 08.00-22.00"
 * "Fr,Sa 10:00-24:00" -> "Jum,Sab 10.00-24.00"
 */
fun jamBukaManusia(openingHours: String): String {
    if (openingHours.isBlank()) return "Belum ada data jam buka"
    if (openingHours.contains("24/7")) return "Setiap hari 24 jam"

    var teks = openingHours
        .replace(",PH", " & hari libur")
        .replace(" PH", " & hari libur")
        .replace("Mo-Su", "Setiap hari")
        .replace("Mo-Fr", "Sen-Jum")
        .replace("Sa-Su", "Sab-Min")
    HARI.forEach { (kode, nama) ->
        teks = teks.replace(Regex("\\b$kode\\b"), nama)
    }
    return teks.replace(":", ".").trim()
}
