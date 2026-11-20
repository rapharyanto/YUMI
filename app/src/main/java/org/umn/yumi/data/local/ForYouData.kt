package org.umn.yumi.data.local

import org.umn.yumi.R
import org.umn.yumi.data.model.RestaurantDetails

/** Sumber data statis untuk tab For You. */
object ForYouData {

    val categories: List<Pair<String, Int>> = listOf(
        Pair("Kopi", R.drawable.kopi),
        Pair("Pedas", R.drawable.pedas),
        Pair("Mie", R.drawable.mie),
        Pair("Cemilan", R.drawable.cemilan),
        Pair("Dessert", R.drawable.desert)
    )

    val forYouList: List<Triple<Int, String, String>> = listOf(
        Triple(R.drawable.bakso_food, "Bakso Solo Samrat", "Bakso, Aneka Es & Masakan Jawa"),
        Triple(R.drawable.sate_taichan_bang_yoyo, "Sate Taichan Bang Yoyo", "Sate & Grill, Street Food"),
        Triple(R.drawable.bu_yudhi, "Kedai Sambal Cobek Bu Yudhi", "Ayam & Bebek, Aneka Sambal"),
        Triple(R.drawable.secreet_sushi, "Secret Sushi by Okinawa Sushi", "Restoran Jepang, All You Can Eat"),
        Triple(R.drawable.obihiro_nikudon, "Obihiro Nikudon", "Restoran Jepang")
    )

    val forYouDetailsList: List<RestaurantDetails> = listOf(
                RestaurantDetails(price = "Rp25.000 - Rp60.000 per orang", hours = "Buka 10.00 - 22.00", location = "Kelapa Dua, Kabupaten Tangerang", distance = "±450 m", rating = "4.9", viewers = "45.0K", tags = listOf("Halal", "Bakso", "Keju Lumer", "Enak", "Ramai")),
                RestaurantDetails(price = "Rp25.000 - Rp50.000 per orang", hours = "Buka 11.00 - 23.00", location = "Tebet, Jakarta Selatan", distance = "±35.1 km", rating = "4.9", viewers = "28.9K", tags = listOf("Halal", "Pedas", "Sate Ayam", "Ramai", "Nongkrong")),
                RestaurantDetails(price = "Rp20.000 - Rp50.000 per orang", hours = "Buka 10.00 - 19.30", location = "Medang, Pagedangan, Kabupaten Tangerang", distance = "±1.1 km", rating = "4.0", viewers = "10.2K", tags = listOf("Halal", "Pedas", "Ayam Penyet", "Murah", "Ramai")),
                RestaurantDetails(price = "Rp250.000 - 500.000 per orang", hours = "Buka 10.00 - 22.00", location = "Bintaro Jaya Xchange Mall 2, Pondok Aren", distance = "±20.8 km", rating = "4.3", viewers = "54.1K", tags = listOf("Halal", "Jepang", "Sushi", "Sashimi", "Casual Dinner")),
                RestaurantDetails(price = "Rp75.000 - Rp100.000 per orang", hours = "Buka 08.00 - 22.00", location = "Blok M, Jakarta Selatan", distance = "±25.6 km", rating = "4.8", viewers = "89.2K", tags = listOf("Halal", "Nikudon", "Enak", "Ramai", "Antrian Panjang"))
    )
}
