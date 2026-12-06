package org.umn.yumi

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.yumi.data.repository.AuthRepository
import org.umn.yumi.data.repository.Bagikan
import org.umn.yumi.data.repository.SesiUser
import org.umn.yumi.data.repository.SinkronProfil
import org.umn.yumi.data.repository.TautanResto
import org.umn.yumi.data.repository.Tersimpan
import org.umn.yumi.ui.screens.ComingSoonScreen
import org.umn.yumi.ui.screens.CreateAccountScreen
import org.umn.yumi.ui.screens.DetailRestoScreen
import org.umn.yumi.ui.screens.ExploreScreen
import org.umn.yumi.ui.screens.ForgotPasswordScreen
import org.umn.yumi.ui.screens.HomeForYou
import org.umn.yumi.ui.screens.HomeNearby
import org.umn.yumi.ui.screens.LayarDenganBottomNav
import org.umn.yumi.ui.screens.LoginScreen
import org.umn.yumi.ui.screens.OpeningScreen
import org.umn.yumi.ui.screens.ProfileScreen
import org.umn.yumi.ui.theme.YumiTheme
import org.umn.yumi.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    /**
     * Id resto dari tautan share yang membuka aplikasi ini.
     * Dikonsumsi sekali oleh AppNavigation, lalu dikosongkan.
     */
    private val tautanMasuk = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1) Siapa user-nya (Firebase UID / tamu) -> kunci tabel profiles.
        SesiUser.segarkan(this)
        // 2) Daftar bookmark dibaca dari SharedPreferences sekali di awal,
        //    lalu disamakan dengan tabel `bookmarks` milik user ini.
        Tersimpan.mulai(this)
        // 3) Pastikan baris profil ada & tarik username/foto dari database.
        SinkronProfil.mulai()

        tautanMasuk.value = idRestoDari(intent)

        setContent {
            YumiTheme {
                AppNavigation(
                    tautanMasuk = tautanMasuk.value,
                    onTautanDipakai = { tautanMasuk.value = null },
                )
            }
        }
    }

    /** Aplikasi sudah berjalan, lalu user menekan tautan share. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        idRestoDari(intent)?.let { tautanMasuk.value = it }
    }

    /**
     * Mengambil id resto dari tautan:
     *   yumi://resto/12          -> host "resto", segmen ["12"]
     *   https://yumi.app/resto/12 -> segmen ["resto", "12"]
     */
    private fun idRestoDari(intent: Intent?): Int? {
        val data = intent?.data ?: return null
        return TautanResto.idDari(data.host, data.pathSegments)
    }
}

@Composable
fun AppNavigation(
    tautanMasuk: Int? = null,
    onTautanDipakai: () -> Unit = {},
    viewModel: MainViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    // Dipakai tombol "Keluar Akun" di halaman Profil.
    val authRepository = remember { AuthRepository() }

    // Dibuka lewat tautan share -> langsung ke halaman detail resto.
    LaunchedEffect(tautanMasuk) {
        if (tautanMasuk != null) {
            navController.navigate("detail/$tautanMasuk")
            onTautanDipakai()
        }
    }

    // Perpindahan antar destinasi bottom navigation.
    //
    // "home" dipakai sebagai anchor popUpTo supaya menekan tab berkali-kali
    // tidak menumpuk backstack; tanpa ini tiap tap menambah satu entri dan
    // tombol back harus ditekan sekali per tab yang pernah dibuka.
    // launchSingleTop mencegah dua salinan layar yang sama ditumpuk,
    // saveState/restoreState mempertahankan posisi scroll tiap tab.
    val pindahKe: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    /**
     * Setelah login/daftar, identitas user berubah (Firebase UID baru).
     * Sesi, bookmark, dan profil harus dibaca ulang supaya data yang tampil
     * memang milik user yang baru masuk.
     */
    val segarkanSesi: () -> Unit = {
        SesiUser.segarkan(context)
        Tersimpan.sinkronkan()
        SinkronProfil.mulai()
    }

    // Aksi yang sama dipakai kartu di For You maupun Nearby.
    val bukaDetail: (Int) -> Unit = { id -> navController.navigate("detail/$id") }
    val bagikanResto: (Int, String) -> Unit = { id, nama -> Bagikan.kirim(context, nama, id) }
    // Bookmark: simpan/hapus lalu beri notifikasi singkat ke user.
    val simpanResto: (Int) -> Unit = { id ->
        val jadiTersimpan = Tersimpan.alihkan(id)
        Toast.makeText(
            context,
            if (jadiTersimpan) "Bookmarks ditambahkan!" else "Bookmarks dihapus!",
            Toast.LENGTH_SHORT,
        ).show()
    }

    val bukaProfil: () -> Unit = { pindahKe("profile") }

    NavHost(
        navController = navController,
        // Mulai dari halaman paling awal (Opening), bukan langsung ke peta.
        // Dulu di sini "map" // TEMP untuk ngebut nguji FASE 1/2 navigasi,
        // akibatnya user nggak pernah lewat layar pembuka & login.
        startDestination = "opening"
    ) {
        // 1. Halaman Opening
        composable("opening") {
            OpeningScreen(
                onMulaiEksplorClick = {
                    navController.navigate("login")
                }
            )
        }

        // 2. Halaman Login
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    segarkanSesi()
                    // Pindah ke Home & hapus halaman Login dari backstack
                    navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onRegisterClick = {
                    navController.navigate("register")
                },
                onForgotPasswordClick = {
                    navController.navigate("forgot_password")
                },
                onGuestClick = {
                    segarkanSesi()
                    navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        // 3. Halaman Register (CreateAccount)
        composable("register") {
            CreateAccountScreen(
                onRegisterSuccess = {
                    segarkanSesi()
                    navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onLoginClick = {
                    navController.popBackStack()
                }
            )
        }

        // 4. Halaman Lupa Kata Sandi (ForgotPassword)
        composable("forgot_password") {
            ForgotPasswordScreen(
                onBackToLoginClick = {
                    navController.popBackStack()
                }
            )
        }

        // 5. Halaman Utama (For You / Nearby) + bottom navigation
        composable("home") {
            // State untuk menyimpan tab yang sedang aktif ("For You" atau "Nearby")
            var selectedTab by viewModel::selectedTab

            LayarDenganBottomNav(
                menuAktif = "beranda",
                onPilihRoute = pindahKe,
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    if (selectedTab == "Nearby") {
                        HomeNearby(
                            selectedTab = selectedTab,
                            onTabSelected = { newTab -> selectedTab = newTab },
                            onRestoClick = bukaDetail,
                            onShareClick = bagikanResto,
                            onBookmarkClick = simpanResto,
                            onProfilClick = bukaProfil,
                        )
                    } else {
                        HomeForYou(
                            selectedTab = selectedTab,
                            onTabSelected = { newTab -> selectedTab = newTab },
                            onRestoClick = bukaDetail,
                            onShareClick = bagikanResto,
                            onBookmarkClick = simpanResto,
                            onProfilClick = bukaProfil,
                            // Banner Voice AI -> halaman Voice AI (SpeechRecognizer
                            // + Gemini + TTS), bukan halaman lain.
                            onVoiceClick = { pindahKe("voice") },
                        )
                    }
                }
            }
        }

        // 6. Jelajah -- ExploreScreen sudah punya Scaffold + BottomNavigationBar
        composable("explore") {
            ExploreScreen(
                onNavigate = pindahKe,
                onBukaResto = bukaDetail,
                onProfilClick = bukaProfil,
            )
        }

        // 7. Profil
        composable("profile") {
            LayarDenganBottomNav(
                menuAktif = "profil",
                onPilihRoute = pindahKe,
            ) { padding ->
                ProfileScreen(
                    modifier = Modifier.padding(padding),
                    onBukaResto = bukaDetail,
                    onLogout = {
                        // 1) Hapus sesi Firebase di perangkat ini.
                        authRepository.signOut()
                        // 2) Baca ulang identitas -> otomatis jatuh ke mode tamu.
                        SesiUser.segarkan(context)
                        // 3) Buang bookmark lama dari memori & SharedPreferences
                        //    supaya akun berikutnya tidak mewarisi daftar ini.
                        Tersimpan.kosongkan()
                        // 4) Kembali ke halaman paling awal, dan habiskan seluruh
                        //    backstack supaya tombol Back tidak bisa masuk lagi ke
                        //    halaman milik sesi lama. popUpTo memakai id graph
                        //    (bukan angka 0) supaya pasti kena — kalau id-nya
                        //    tidak ketemu, Navigation mengabaikan popUpTo dan
                        //    halaman lama tetap bisa di-Back.
                        navController.navigate("opening") {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
        }

        // 8. Peta kuliner — fase DEFAULT (semua resto dari database + chip filter)
        composable("map") {
            LayarDenganBottomNav(
                menuAktif = "peta",
                onPilihRoute = pindahKe,
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    org.umn.yumi.ui.screens.PetaPage(
                        onProfilClick = bukaProfil,
                        onBukaResto = bukaDetail,
                        // Tombol "Rute" di sheet detail -> FASE 1 (Map Direction)
                        onBukaRute = { id -> navController.navigate("rute/$id") },
                    )
                }
            }
        }

        // 8b. Halaman rute menuju resto terpilih (dari Detail Resto -> "Buka Rute")
        composable(
            route = "rute/{restoId}",
            arguments = listOf(
                navArgument("restoId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val restoId = backStackEntry.arguments?.getInt("restoId") ?: 0

            org.umn.yumi.ui.screens.MapLocationScreen(
                restoId = restoId,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        // 9. Voice AI (SpeechRecognizer + Gemini + TTS)
        composable("voice") {
            LayarDenganBottomNav(
                menuAktif = "voice_ai",
                onPilihRoute = pindahKe,
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    org.umn.yumi.ui.screens.VoiceAiScreen(
                        onBukaPeta = { pindahKe("map") },
                        onKembali = { pindahKe("home") },
                        onBukaResto = bukaDetail,
                    )
                }
            }
        }

        // 10. Halaman Detail Restoran — data diambil dari tabel `restaurants`
        //     berdasarkan id resto yang diklik di For You / Nearby.
        composable(
            route = "detail/{restoId}",
            arguments = listOf(
                navArgument("restoId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val restoId = backStackEntry.arguments?.getInt("restoId") ?: 0

            DetailRestoScreen(
                restoId = restoId,
                onBack = { navController.popBackStack() },
                // "Buka Rute" -> halaman rute untuk resto INI, membawa restoId
                // supaya rute mengarah ke resto yang dipilih.
                onBukaRute = { id -> navController.navigate("rute/$id") },
                onBagikan = { nama -> Bagikan.kirim(context, nama, restoId) },
                tersimpan = Tersimpan.berisi(restoId),
                onBookmark = {
                    val jadi = Tersimpan.alihkan(restoId)
                    Toast.makeText(
                        context,
                        if (jadi) "Bookmarks ditambahkan!" else "Bookmarks dihapus!",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AppNavigationPreview() {
    YumiTheme {
        AppNavigation()
    }
}
