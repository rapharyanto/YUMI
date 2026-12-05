package org.umn.yumi.data.local

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.Color
import org.umn.yumi.data.model.Notif
import org.umn.yumi.data.model.Pencapaian

/** Sumber data statis untuk halaman Profil (nilai identik dengan versi lama). */
object ProfileData {

    private val PfKrim = Color(0xFFFAEBDB)
    private val PfOranyeMerah = Color(0xFFFF4500)
    private val PfOranye = Color(0xFFFF8C00)
    private val PfMerah = Color(0xFFA51C1C)
    private val PfEmas = Color(0xFFFFD700)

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
