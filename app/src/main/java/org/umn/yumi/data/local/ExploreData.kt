package org.umn.yumi.data.local

import org.umn.yumi.R
import org.umn.yumi.data.model.ExploreReview

/** Sumber data statis untuk halaman Jelajah. */
object ExploreData {

    val reviews: List<ExploreReview> = listOf(
            ExploreReview(
                name = "Sarah A.",
                badge = "Top Foodie Jakarta",
                level = "Level 6 Epicure",
                place = "Bakso Solo Samrat, Senopati",
                taste = "9.8/10",
                atmosphere = "8.5/10",
                price = "Nilai Uang",
                description = "Kuah kaldunya rich banget, sumsumnya gurih parah! Sambalnya wajib coba, pedas nagih. Jangan lupa pesan es kelapa mudanya!",
                image = R.drawable.bakso_food,
                avatar = R.drawable.avatar_sarah,
                restoName = "Bakso Solo Samrat"
            ),
            ExploreReview(
                name = "Dinda P.",
                badge = "Coffee Hunter",
                level = "Level 4 Explorer",
                place = "Kopi Kenangan, Jakarta Selatan",
                taste = "9.2/10",
                atmosphere = "8.7/10",
                price = "Worth It",
                description = "Kopi susunya creamy dengan rasa gula aren yang pas. Roti cokelatnya cocok banget buat teman nugas atau nongkrong sore!",
                image = R.drawable.kopi_kenangan_food,
                avatar = R.drawable.avatar_sarah,
                restoName = "Kopi Kenangan"
            ),
            ExploreReview(
                name = "Raka M.",
                badge = "Cafe Explorer",
                level = "Level 5 Explorer",
                place = "Kopi Nako, Jakarta Selatan",
                taste = "9.0/10",
                atmosphere = "9.1/10",
                price = "Worth It",
                description = "Kopi dinginnya menyegarkan dan roti panggangnya cocok buat camilan. Tempatnya nyaman buat ngobrol santai bareng teman!",
                image = R.drawable.kopi_nako_food,
                avatar = R.drawable.avatar_sarah,
                restoName = "Kopi Nako"
            )
    )

    val filters: List<String> = listOf(
        "Terbaru",
        "Foto Terbaik",
        "Paling Viral",
        "Rekomendasi"
    )
}
