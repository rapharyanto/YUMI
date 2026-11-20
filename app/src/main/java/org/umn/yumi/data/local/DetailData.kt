package org.umn.yumi.data.local

import org.umn.yumi.R
import org.umn.yumi.data.model.RestoDetailData

/** Sumber data statis untuk halaman Detail Restoran. */
object DetailData {

    val tabs: List<String> = listOf(
        "Menu Populer",
        "Review & Foto",
        "Info Lengkap"
    )

fun getRestoData(restoName: String): RestoDetailData {
    return when {
        restoName.contains("kenangan", ignoreCase = true) -> RestoDetailData(
            name = "Kopi Kenangan",
            category = "Kopi, Roti & Minuman",
            image = R.drawable.kopi_kenangan_food,
            location = "Jakarta Selatan",
            rating = "4.8",
            priceRange = "Rp15.000–45.000/orang",
            distance = "Dekat dari lokasimu",
            openingHours = "Setiap hari • 08.00–22.00",
            menuName = "Kopi Susu Gula Aren",
            menuDescription = "Kopi susu creamy dengan perpaduan gula aren yang pas.",
            menuPrice = "Rp22.000",
            review = "Kopi susunya creamy dan rasa gula arennya pas. Cocok untuk teman nugas!",
            reviewCount = "1.250"
        )

        restoName.contains("nako", ignoreCase = true) -> RestoDetailData(
            name = "Kopi Nako",
            category = "Kopi, Roti & Camilan",
            image = R.drawable.kopi_nako_food,
            location = "Jakarta Selatan",
            rating = "4.7",
            priceRange = "Rp20.000–50.000/orang",
            distance = "Dekat dari lokasimu",
            openingHours = "Setiap hari • 09.00–22.00",
            menuName = "Es Kopi Nako",
            menuDescription = "Kopi dingin yang menyegarkan, cocok ditemani roti panggang.",
            menuPrice = "Rp23.000",
            review = "Kopinya menyegarkan dan tempatnya nyaman buat ngobrol bareng teman.",
            reviewCount = "980"
        )

        else -> RestoDetailData(
            name = "Bakso Solo Samrat",
            category = "Bakso, Aneka Es & Masakan Jawa",
            image = R.drawable.bakso_food,
            location = "Tebet Barat, Jakarta Selatan",
            rating = "4.9",
            priceRange = "Rp25.000–60.000/orang",
            distance = "450 m dari lokasimu",
            openingHours = "Setiap hari • 10.00–22.00",
            menuName = "Bakso Urat Granat Jumbo",
            menuDescription = "Bakso urat sapi dengan tekstur padat dan cita rasa gurih pedas.",
            menuPrice = "Rp35.000",
            review = "Kuah kaldunya gurih banget, baksonya empuk dan porsinya memuaskan!",
            reviewCount = "2.180"
        )
    }
}
}
