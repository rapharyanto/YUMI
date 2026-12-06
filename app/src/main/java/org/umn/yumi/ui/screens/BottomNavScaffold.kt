package org.umn.yumi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.yumi.ui.components.BottomNavigationBar
import org.umn.yumi.ui.theme.YumiCream
import org.umn.yumi.ui.theme.YumiMutedText
import org.umn.yumi.ui.theme.YumiRed
import org.umn.yumi.ui.theme.YumiText

/**
 * Peta dari id menu BottomNavigationBar ke route di NavHost.
 *
 * BottomNavigationBar bicara dalam id menu ("beranda", "jelajah", ...),
 * sedangkan NavController bicara dalam route ("home", "explore", ...).
 * Satu peta ini dipakai semua layar supaya tidak ada menu yang diam-diam
 * tidak punya tujuan.
 */
val MenuKeRoute: Map<String, String> = mapOf(
    "beranda" to "home",
    "jelajah" to "explore",
    "peta" to "map",
    "profil" to "profile",
    "voice_ai" to "voice",
)

/**
 * Tinggi bagian tombol Voice AI yang menonjol ke atas bar merah.
 *
 * BottomNavigationBar sengaja diukur setinggi 80.dp: 60.dp bar merah +
 * 20.dp ruang untuk lingkaran mic yang naik ke atas bar. Efek sampingnya,
 * padding bawah dari Scaffold ikut 80.dp, sehingga isi layar berhenti 20.dp
 * di ATAS bibir bar dan menyisakan pita kosong tepat di atas tulisan
 * Beranda/Jelajah/Peta/Profil.
 *
 * Nilai ini dipotong dari padding bawah ([PaddingIsi]) supaya konten turun
 * sampai bibir bar merah, dan tombol Voice AI yang mengambang menimpa
 * sedikit konten di belakangnya -- persis seperti bottom bar dengan FAB.
 */
val TonjolanTombolVoice = 20.dp

/**
 * Padding dari Scaffold -> padding untuk isi layar, dengan bagian bawah
 * dipotong [TonjolanTombolVoice].
 *
 * Dipakai semua layar yang memakai bottom navigation supaya batas bawah
 * kontennya seragam: bibir bar merah, bukan ujung atas tombol Voice AI.
 */
@Composable
fun PaddingIsi(padding: PaddingValues): PaddingValues {
    val arah = LocalLayoutDirection.current
    return PaddingValues(
        start = padding.calculateStartPadding(arah),
        top = padding.calculateTopPadding(),
        end = padding.calculateEndPadding(arah),
        bottom = (padding.calculateBottomPadding() - TonjolanTombolVoice)
            .coerceAtLeast(0.dp),
    )
}

/**
 * Membungkus isi layar dengan bottom navigation yang sama di semua
 * destinasi utama.
 *
 * Kenapa dibungkus di sini: sebelumnya BottomNavigationBar cuma dipakai
 * ExploreScreen, sementara route "home" merender HomeNearby/HomeForYou
 * tanpa Scaffold sama sekali -- akibatnya bottom nav tidak muncul di
 * layar mana pun. Dengan pembungkus ini bottom nav konsisten tanpa harus
 * diduplikasi di tiap screen.
 *
 * Catatan: ExploreScreen sudah punya Scaffold + BottomNavigationBar sendiri,
 * jadi layar itu TIDAK boleh dibungkus lagi di sini -- bottom nav-nya
 * akan muncul dua kali.
 */
@Composable
fun LayarDenganBottomNav(
    menuAktif: String,
    onPilihRoute: (String) -> Unit,
    isi: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = YumiCream,
        bottomBar = {
            BottomNavigationBar(
                selectedMenu = menuAktif,
                onMenuSelected = { menu ->
                    MenuKeRoute[menu]?.let(onPilihRoute)
                },
            )
        },
        // Isi layar menerima padding yang bagian bawahnya sudah dipotong
        // [TonjolanTombolVoice] -- lihat PaddingIsi().
        content = { inner -> isi(PaddingIsi(inner)) },
    )
}

/**
 * Layar pengganti untuk destinasi yang fiturnya belum dibangun.
 *
 * Lebih jujur daripada tombol yang tidak berbuat apa-apa, dan sekaligus
 * menunjukkan roadmap: "peta" menunggu Google Maps API, "voice_ai"
 * menunggu Gemini API.
 */
@Composable
fun ComingSoonScreen(
    judul: String,
    penjelasan: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(YumiCream)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = YumiRed,
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                Text(
                    text = "Segera Hadir",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Text(
                text = judul,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = YumiText,
                textAlign = TextAlign.Center,
            )
            Text(
                text = penjelasan,
                fontSize = 14.sp,
                color = YumiMutedText,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp,
            )
        }
    }
}
