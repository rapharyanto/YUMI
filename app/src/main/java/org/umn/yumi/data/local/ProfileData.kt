package org.umn.yumi.data.local

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Color
import org.umn.yumi.data.model.Kategori
import org.umn.yumi.data.model.Kunjungan
import org.umn.yumi.data.model.Notif
import org.umn.yumi.data.model.Pencapaian
import org.umn.yumi.data.model.Resto

/** Sumber data statis untuk halaman Profil (nilai identik dengan versi lama). */
object ProfileData {

    private val PfKrim = Color(0xFFFAEBDB)
    private val PfOranyeMerah = Color(0xFFFF4500)
    private val PfOranye = Color(0xFFFF8C00)
    private val PfMerah = Color(0xFFA51C1C)
    private val PfEmas = Color(0xFFFFD700)

    val daftarTersimpan = listOf(
    Resto("Bakso Solo Samrat", "Senopati, Jakarta Selatan", Kategori.MAKAN_MALAM, "Tersimpan 2 hari lalu",
        "4.8", "Buka sekarang • 2.1 km", "Buka Maps", Icons.Outlined.Explore,
        foto = "foto_bakso_solo_samrat"),

    Resto("Kopi Kenangan Bolsena", "Ruko Bolsena, Blok B No. 18 & 19, Gading Serpong", Kategori.KOPI_WFH, "Tempat WFH Favorit ☕",
        "4.8", "Banyak colokan & Wi-Fi cepat", "Menu", Icons.Outlined.MenuBook,
        foto = "kopi_kenangan"),

    Resto("Sei Sapi Aroma Asap", "Gandaria, Kebayoran Baru", Kategori.MAKAN_MALAM, "Must try weekend 🔥",
        "4.9", "Diskon 20% NyamPay", "Koleksi", Icons.Outlined.BookmarkAdd,
        foto = "sei_sapi"),

    Resto("Burger Beef Chese Cremini", "Ruko Melody, Blok B No.030", Kategori.KOPI_WFH, "Manual brew juara",
        "4.9", "Buka sampai 21.00", "Menu", Icons.Outlined.MenuBook,
        foto = "cremini"),

    Resto("Lekker dan Kopi Bojong Nangka", "Ruko Dasana Indah Blok RT.1 No. 10, Bojong Nangka, Kab. Tangerang", Kategori.MAKAN_MALAM, "Sambalnya nampol 🌶️",
        "4.8", "Buka sekarang • 4.3 km", "Buka Maps", Icons.Outlined.Explore,
        foto = "nasigoreng"),

    Resto("Fore Coffee", "Eastvara Mall, Jl. BSD Boulevard Utara, Cijantra", Kategori.KOPI_WFH, "Sepi & nyaman",
        "4.9", "Colokan banyak, AC dingin", "Menu", Icons.Outlined.MenuBook,
        foto = "fore"),

    Resto("STUCAF (Student Cafe & Billiard)", "Ruko Alloggio Timur Jl. Alloggio Raya No. 1 & 2, Medang", Kategori.MAKAN_MALAM, "Cocok buat larut malam",
        "4.5", "Buka 09.00 – 02.00", "Buka Maps", Icons.Outlined.Explore,
        foto = "stucaf")
)

    val daftarRiwayat = listOf(
    Kunjungan("Bakso Solo Samrat", "18 Okt 2026", "Kuahnya gurih, baksonya besar. Wajib balik lagi!", 5, true),
    Kunjungan("Lekker dan kopi Bojong Nangka", "19 Okt 2026", "Ngerjain tugas 3 jam, wifinya stabil.", 4, true),
    Kunjungan("Ayam bu Yudhi", "11 Okt 2026", "Sambal terasinya juara, pedasnya pas.", 5, true),
    Kunjungan("Kopi Kenangan Bolsena", "7 Okt 2026", "Ramai saat jam makan siang.", 4, false),
    Kunjungan("Sei Sapi Aroma Asap", "2 Okt 2026", "Dagingnya empuk, porsi lumayan.", 5, true)
)

    val daftarPencapaian = listOf(
    Pencapaian("Master Sambal", "Tier Emas", Icons.Filled.LocalFireDepartment, PfKrim, PfOranyeMerah, true),
    Pencapaian("Coffee Hunter", "24 kafe dikunjungi", Icons.Filled.Coffee, PfKrim, PfOranye, true),
    Pencapaian("Reviewer Jujur", "Top 5% reviewer", Icons.Filled.Verified, PfKrim, PfMerah, true),
    Pencapaian("Kolektor Resto", "26 resto tersimpan", Icons.Filled.Bookmark, PfKrim, PfMerah, true),
    Pencapaian("Penjelajah Malam", "10 resto makan malam", Icons.Outlined.Explore, PfKrim, PfOranye, true),
    Pencapaian("Influencer Mini", "3.4k pembaca", Icons.Filled.Star, PfKrim, PfEmas, true),
    Pencapaian("Raja Bakso", "Kunjungi 10 resto bakso (6/10)", Icons.Outlined.Place, Color(0xFFEDEDED), Color(0xFF9E9E9E), false),
    Pencapaian("Pemburu Diskon", "Pakai 10 promo (4/10)", Icons.Filled.EmojiEvents, Color(0xFFEDEDED), Color(0xFF9E9E9E), false),
    Pencapaian("Foto Juara", "Unggah 20 foto makanan (8/20)", Icons.Filled.Person, Color(0xFFEDEDED), Color(0xFF9E9E9E), false)
)

    val namaFilter: List<String> = listOf("Semua", "Kopi & WFH", "Makan Malam Enak")

    val daftarNotif = listOf(
    Notif("Review kamu disukai", "Rina dan 12 orang lain menyukai review Bakso Solo Samrat.", "5 menit lalu"),
    Notif("Pembaca baru", "Dimas mulai mengikuti profil kulinermu.", "1 jam lalu"),
    Notif("Diskon untukmu", "Sei Sapi Aroma Asap: diskon 20% pakai NyamPay.", "Kemarin"),
    Notif("Pencapaian hampir terbuka", "4 promo lagi untuk membuka Pemburu Diskon.", "2 hari lalu")
)
}
