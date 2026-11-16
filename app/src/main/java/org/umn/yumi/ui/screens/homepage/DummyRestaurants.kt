package org.umn.yumi.ui.screens.homepage

import org.umn.yumi.R
import org.umn.yumi.data.model.Restaurant

/**
 * Data cadangan offline.
 *
 * Dipakai hanya kalau fetch ke Supabase gagal (wifi jelek saat presentasi,
 * atau local.properties belum diisi). Nilainya sama persis dengan 7 resto
 * yang sebelumnya hardcoded di NearbyTab.kt, termasuk koordinatnya, jadi
 * tampilan dan jarak yang ditampilkan tidak berubah.
 *
 * `localImageRes` diisi drawable lokal supaya foto tetap muncul walaupun
 * Supabase Storage tidak terjangkau. Data asli dari DB punya field ini null
 * dan memakai `imageUrl`.
 */
object DummyRestaurants {
    val fallback: List<Restaurant> = listOf(
        Restaurant(
            id = 1,
            name = "Kopi Kenangan",
            category = "Kedai Kopi, Roti & Minuman",
            priceRange = "Rp15.000 - Rp45.000 per orang",
            openingHours = "Buka 08.00 - 22.00",
            location = "Ruko Bolsena, Kabupaten Tangerang",
            rating = 4.8,
            viewers = 15400,
            tags = listOf("Halal", "Kopi", "Roti", "Enak", "Nongkrong"),
            lat = -6.24221,
            lng = 106.632674,
            localImageRes = R.drawable.kopi_kenangan_food,
        ),
        Restaurant(
            id = 2,
            name = "Kwetiau 28 AHo",
            category = "Restoran China",
            priceRange = "Rp50.000 - Rp75.000 per orang",
            openingHours = "Buka 09.00 - 23.00",
            location = "Summarecon Digital Center, Kabupaten Tangerang",
            rating = 4.5,
            viewers = 1200,
            tags = listOf("Halal", "Kwetiau Sapi", "Nasi Goreng", "Enak", "Garansi"),
            lat = -6.255731,
            lng = 106.621273,
            localImageRes = R.drawable.kwetiau_aho,
        ),
        Restaurant(
            id = 3,
            name = "McDonald's",
            category = "Restoran Cepat Saji",
            priceRange = "Rp30.000 - Rp75.000 per orang",
            openingHours = "Buka 24 Jam",
            location = "Summarecon Digital Center, Kabupaten Tangerang",
            rating = 4.7,
            viewers = 17000,
            tags = listOf("Halal", "Ayam Spicy", "Es Krim", "Burger", "Wi-Fi"),
            lat = -6.256435,
            lng = 106.621304,
            localImageRes = R.drawable.mekdi,
        ),
        Restaurant(
            id = 4,
            name = "Podjok Selera Nusantara",
            category = "Restoran Indonesia",
            priceRange = "Rp25.000 - Rp50.000 per orang",
            openingHours = "Buka 10.00 - 22.00",
            location = "8N & 8M, Jl. Quantum Raya, Kabupaten Tangerang",
            rating = 3.3,
            viewers = 1300,
            tags = listOf("Halal", "Rumahan", "Dekat Kampus", "Murah Meriah"),
            lat = -6.2574,
            lng = 106.615284,
            localImageRes = R.drawable.podjok_nusantara,
        ),
        Restaurant(
            id = 5,
            name = "Warton Gading Serpong",
            category = "Warung Tegal",
            priceRange = "Rp25.000 - Rp50.000 per orang",
            openingHours = "Buka 09.00 - 17.00",
            location = "Ruko Newton Barat, Kabupaten Tangerang",
            rating = 3.5,
            viewers = 2400,
            tags = listOf("Halal", "Prasmanan", "Porsi Mantap", "Murah Meriah"),
            lat = -6.254177,
            lng = 106.615074,
            localImageRes = R.drawable.warton,
        ),
        Restaurant(
            id = 6,
            name = "Five Monkeys Burger",
            category = "Restoran Hamburger",
            priceRange = "Rp75.000 - Rp100.000 per orang",
            openingHours = "Buka 10.00 - 21.00",
            location = "Bez Walk South Wing, Kabupaten Tangerang",
            rating = 4.2,
            viewers = 5600,
            tags = listOf("Halal", "Burger", "Daging Juicy", "Aesthetic"),
            lat = -6.261312,
            lng = 106.622915,
            localImageRes = R.drawable.five_monkeys,
        ),
        Restaurant(
            id = 7,
            name = "Kedai Sambal Cobek Bu Yudhi",
            category = "Ayam & Bebek, Aneka Sambal",
            priceRange = "Rp20.000 - Rp50.000 per orang",
            openingHours = "Buka 10.00 - 19.30",
            location = "Medang, Pagedangan, Kabupaten Tangerang",
            rating = 4.0,
            viewers = 10200,
            tags = listOf("Halal", "Pedas", "Ayam Penyet", "Murah", "Ramai"),
            lat = -6.262559,
            lng = 106.610976,
            localImageRes = R.drawable.bu_yudhi,
        )
    )
}
