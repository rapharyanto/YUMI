package org.umn.yumi

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.yumi.ui.screens.ComingSoonScreen
import org.umn.yumi.ui.screens.CreateAccountScreen
import org.umn.yumi.ui.screens.ExploreScreen
import org.umn.yumi.ui.screens.ForgotPasswordScreen
import org.umn.yumi.ui.screens.LayarDenganBottomNav
import org.umn.yumi.ui.screens.LoginScreen
import org.umn.yumi.ui.screens.MapLocationScreen
import org.umn.yumi.ui.screens.OpeningScreen
import org.umn.yumi.ui.screens.ProfileScreen
import org.umn.yumi.ui.screens.homepage.HomeForYou
import org.umn.yumi.ui.screens.homepage.HomeNearby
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
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current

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

    val selectedMenu = when (currentRoute) {
        "home" -> "beranda"
        "explore" -> "jelajah"
        "map_location" -> "peta"
        "profile" -> "profil"
        else -> "beranda"
    }

    val showBottomBar = currentRoute in listOf("home", "explore", "map_location", "profile")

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
            var selectedTab by remember { mutableStateOf("For You") }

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

        // 8. Peta -- fitur belum dibangun (rencana: Google Maps API)
        composable("map") {
            LayarDenganBottomNav(
                menuAktif = "peta",
                onPilihRoute = pindahKe,
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    ComingSoonScreen(
                        judul = "Peta Kuliner",
                        penjelasan = "Melihat resto di sekitar kamu lewat peta nyata.\n" +
                            "Fitur ini menunggu integrasi Google Maps API.",
                    )
                }
            }
        }

        // 9. Voice AI -- fitur belum dibangun (rencana: Gemini API)
        composable("voice") {
            LayarDenganBottomNav(
                menuAktif = "voice_ai",
                onPilihRoute = pindahKe,
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    ComingSoonScreen(
                        judul = "Voice Assistant",
                        penjelasan = "Minta rekomendasi makanan pakai suara.\n" +
                            "Fitur ini menunggu integrasi Gemini API.",
                    )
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

            composable("forgot_password") {
                ForgotPasswordScreen(
                    onBackToLoginClick = {
                        navController.popBackStack()
                    }
                )
            }

            composable("home") {
                var selectedTab by rememberSaveable { mutableStateOf("For You") }
                val listState = rememberLazyListState()
                val coroutineScope = rememberCoroutineScope()

                var bookmarkedRestos by remember { mutableStateOf(setOf<String>()) }

                val onRestoClick: (String) -> Unit = { restoName ->
                    navController.navigate("detail_resto/$restoName")
                }

                val onMapClick: () -> Unit = {
                    navController.navigate("map_location")
                }

                val onShareClick: (String) -> Unit = { restoName ->
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, "Yuk, cobain kulineran seru di $restoName lewat aplikasi YUMI!")
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Bagikan via")
                    context.startActivity(shareIntent)
                }

                val onBookmarkClick: (String) -> Unit = { restoName ->
                    if (bookmarkedRestos.contains(restoName)) {
                        bookmarkedRestos = bookmarkedRestos - restoName
                        Toast.makeText(context, "$restoName dihapus dari bookmark", Toast.LENGTH_SHORT).show()
                    } else {
                        bookmarkedRestos = bookmarkedRestos + restoName
                        Toast.makeText(context, "Berhasil disimpan ke bookmark!", Toast.LENGTH_SHORT).show()
                    }
                }

                if (selectedTab == "Nearby") {
                    HomeNearby(
                        selectedTab = selectedTab,
                        onTabSelected = { newTab -> selectedTab = newTab },
                        onRestoClick = onRestoClick,
                        onMapClick = onMapClick,
                        onShareClick = onShareClick,
                        onBookmarkClick = onBookmarkClick,
                        bookmarkedItems = bookmarkedRestos
                    )
                } else {
                    HomeForYou(
                        selectedTab = selectedTab,
                        onTabSelected = { newTab -> selectedTab = newTab },
                        onRestoClick = onRestoClick,
                        onSeeAllClick = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(index = 3)
                            }
                        },
                        listState = listState,
                        onShareClick = onShareClick,
                        onBookmarkClick = onBookmarkClick,
                        bookmarkedItems = bookmarkedRestos
                    )
                }
            }

            composable(
                route = "detail_resto/{restoName}",
                arguments = listOf(
                    navArgument("restoName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val restoName = backStackEntry.arguments?.getString("restoName") ?: "Bakso Solo Samrat"
                DetailRestoScreen(
                    restoName = restoName,
                    onBack = {
                        navController.popBackStack()
                    },
                    onNavigate = { navAction ->
                        if (navAction == "map") {
                            navController.navigate("map_location")
                        } else if (navAction == "share") {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "Cek $restoName di YUMI!")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan via"))
                        } else if (navAction == "bookmark") {
                            Toast.makeText(context, "Berhasil disimpan ke bookmark!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            composable("map_location") {
                MapLocationScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onOpenGoogleMaps = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com"))
                        context.startActivity(intent)
                    }
                )
            }

            composable("explore") {
                ExploreScreen(
                    onNavigate = { route ->
                        when (route) {
                            "home" -> navController.navigate("home")
                            "explore" -> navController.navigate("explore")
                            "map" -> navController.navigate("map_location")
                            "profile" -> navController.navigate("profile")
                            "voice" -> {
                                Toast.makeText(
                                    context,
                                    "Voice AI diaktifkan!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            "location", "notifications" -> {
                                Toast.makeText(
                                    context,
                                    "Fitur ini belum tersedia.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            else -> {
                                if (route.startsWith("detail_resto/")) {
                                    navController.navigate(route)
                                }
                            }
                        }
                    }
                )
            }

            composable("profile") {
                ProfileScreen()
            }
        }

      
        if (showBottomBar) {
            BottomNavigationBar(
                selectedMenu = selectedMenu,
                onMenuSelected = { menu ->
                    val targetRoute = when (menu) {
                        "beranda" -> "home"
                        "jelajah" -> "explore"
                        "peta" -> "map_location"
                        "profil" -> "profile"
                        "voice_ai" -> {
                            Toast.makeText(context, "Voice AI diaktifkan!", Toast.LENGTH_SHORT).show()
                            null
                        }
                        else -> null
                    }

                    if (targetRoute != null && currentRoute != targetRoute) {
                        navController.navigate(targetRoute) {
                            popUpTo("home") {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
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