package org.umn.yumi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.yumi.ui.viewmodel.MainViewModel
import org.umn.yumi.ui.screens.ComingSoonScreen
import org.umn.yumi.ui.screens.CreateAccountScreen
import org.umn.yumi.ui.screens.ExploreScreen
import org.umn.yumi.ui.screens.ForgotPasswordScreen
import org.umn.yumi.ui.screens.LayarDenganBottomNav
import org.umn.yumi.ui.screens.LoginScreen
import org.umn.yumi.ui.screens.OpeningScreen
import org.umn.yumi.ui.screens.ProfileScreen
import org.umn.yumi.ui.screens.HomeForYou
import org.umn.yumi.ui.screens.HomeNearby
import org.umn.yumi.ui.theme.YumiTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            YumiTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(
    viewModel: MainViewModel = viewModel(),
) {
    val navController = rememberNavController()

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

    NavHost(
        navController = navController,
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
                            onTabSelected = { newTab ->
                                selectedTab = newTab
                            }
                        )
                    } else {
                        HomeForYou(
                            selectedTab = selectedTab,
                            onTabSelected = { newTab ->
                                selectedTab = newTab
                            }
                        )
                    }
                }
            }
        }

        // 6. Jelajah -- ExploreScreen sudah punya Scaffold + BottomNavigationBar
        composable("explore") {
            ExploreScreen(onNavigate = pindahKe)
        }

        // 7. Profil
        composable("profile") {
            LayarDenganBottomNav(
                menuAktif = "profil",
                onPilihRoute = pindahKe,
            ) { padding ->
                ProfileScreen(modifier = Modifier.padding(padding))
            }
        }

        // 8. Peta kuliner (OSM + rute dari lokasi user)
        composable("map") {
            LayarDenganBottomNav(
                menuAktif = "peta",
                onPilihRoute = pindahKe,
            ) { padding ->
                val mapViewModel: org.umn.yumi.ui.viewmodel.NearbyViewModel = viewModel()
                var terpilih by remember { mutableStateOf<org.umn.yumi.data.model.Restaurant?>(null) }
                val daftar = when (val s = mapViewModel.uiState) {
                    is org.umn.yumi.ui.viewmodel.NearbyUiState.Success -> s.restos
                    is org.umn.yumi.ui.viewmodel.NearbyUiState.Error -> s.fallback
                    else -> emptyList()
                }
                Box(modifier = Modifier.padding(padding)) {
                    org.umn.yumi.ui.screens.RestoMapScreen(
                        restos = daftar,
                        selected = terpilih,
                        onSelect = { terpilih = it },
                    )
                }
            }
        }

        // 9. Voice AI (SpeechRecognizer + Gemini + TTS)
        composable("voice") {
            LayarDenganBottomNav(
                menuAktif = "voice_ai",
                onPilihRoute = pindahKe,
            ) { padding ->
                val daftarViewModel: org.umn.yumi.ui.viewmodel.NearbyViewModel = viewModel()
                val daftar = when (val s = daftarViewModel.uiState) {
                    is org.umn.yumi.ui.viewmodel.NearbyUiState.Success -> s.restos
                    is org.umn.yumi.ui.viewmodel.NearbyUiState.Error -> s.fallback
                    else -> emptyList()
                }
                Box(modifier = Modifier.padding(padding)) {
                    org.umn.yumi.ui.screens.VoiceAiScreen(restos = daftar)
                }
            }
        }

        // 10. Halaman Detail Makanan (Pengiriman Argument)
        composable(
            route = "detail/{foodId}",
            arguments = listOf(
                navArgument("foodId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val foodId = backStackEntry.arguments?.getString("foodId") ?: ""

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFDF8FF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Detail Makanan ID: $foodId\n(Tampilan DetailFoodScreen)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1C1A28),
                    textAlign = TextAlign.Center
                )
            }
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