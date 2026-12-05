package org.umn.yumi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.umn.yumi.R
import org.umn.yumi.data.model.RentangHarga
import org.umn.yumi.data.repository.Tersimpan
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.jarakDari
import org.umn.yumi.ui.icons.BookmarkTerisi
import org.umn.yumi.ui.screens.homepage.LocalRestoImages
import org.umn.yumi.ui.viewmodel.NearbyUiState
import org.umn.yumi.ui.viewmodel.NearbyViewModel
import org.umn.yumi.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeNearby(
    selectedTab: String = "Nearby",
    onTabSelected: (String) -> Unit = {},
    onRestoClick: (Int) -> Unit = {},
    onShareClick: (Int, String) -> Unit = { _, _ -> },
    onBookmarkClick: (Int) -> Unit = {},
    onProfilClick: () -> Unit = {},
    viewModel: NearbyViewModel = viewModel(),
) {
    val uiState = viewModel.uiState
    val context = LocalContext.current

    // Minta izin lokasi saat Nearby dibuka, lalu kirim GPS ke ViewModel.
    val izinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        if (hasil.values.any { it }) {
            ambilLokasiGps(context) { lat, lng -> viewModel.updateUserLocation(lat, lng) }
        }
    }

    LaunchedEffect(Unit) {
        val punya = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (punya) {
            ambilLokasiGps(context) { lat, lng -> viewModel.updateUserLocation(lat, lng) }
        } else {
            izinLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    var tampilkanDialogHarga by remember { mutableStateOf(false) }

    // Dibaca di sini (bukan di dalam lambda LazyColumn) supaya perubahan
    // filter dan data benar-benar memicu recomposition.
    val bukaSekarang = viewModel.bukaSekarang
    val ratingTinggi = viewModel.ratingTinggi
    val hanyaHalal = viewModel.hanyaHalal
    val rentangHarga = viewModel.rentangHarga
    val userLat = viewModel.userLat
    val userLng = viewModel.userLng
    val daftarResto = viewModel.daftarTampil()

    if (tampilkanDialogHarga) {
        AlertDialog(
            onDismissRequest = { tampilkanDialogHarga = false },
            title = { Text("Rentang harga", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    RentangHarga.values().forEach { rentang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.pilihRentangHarga(rentang)
                                    tampilkanDialogHarga = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = rentangHarga == rentang,
                                onClick = {
                                    viewModel.pilihRentangHarga(rentang)
                                    tampilkanDialogHarga = false
                                },
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = rentang.label,
                                fontSize = 14.sp,
                                color = Color(0xff59413c),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tampilkanDialogHarga = false }) {
                    Text("Tutup")
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(YumiCream)
    ) {
        Header(onProfilClick = onProfilClick)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(YumiCream)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // tab switcher
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(YumiRedCream)
                    .padding(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color.Transparent)
                            .clickable { onTabSelected("For You") },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_for_you),
                                contentDescription = "For You Icon",
                                colorFilter = ColorFilter.tint(YumiRed),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "For You",
                                color = YumiRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                brush = Brush.linearGradient(
                                    0f to YumiRed,
                                    1f to YumiAccentOrange
                                )
                            )
                            .clickable { onTabSelected("Nearby") },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_nearby),
                                contentDescription = "Nearby Icon",
                                colorFilter = ColorFilter.tint(YumiCream),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Nearby",
                                color = YumiCream,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // filter chips horizontal
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    ChipSaring(
                        label = "Buka Sekarang",
                        ikon = R.drawable.ic_jam_buka,
                        aktif = bukaSekarang,
                        onClick = { viewModel.toggleBukaSekarang() },
                    )
                }
                item {
                    ChipSaring(
                        label = "Rating 4.5+",
                        ikon = R.drawable.ic_bintang_rating,
                        aktif = ratingTinggi,
                        onClick = { viewModel.toggleRatingTinggi() },
                    )
                }
                item {
                    ChipSaring(
                        label = "Halal",
                        ikon = R.drawable.ic_halal,
                        aktif = hanyaHalal,
                        onClick = { viewModel.toggleHalal() },
                    )
                }
                item {
                    ChipSaring(
                        label = if (rentangHarga == RentangHarga.SEMUA) "Harga" else rentangHarga.label,
                        ikon = R.drawable.ic_harga,
                        aktif = rentangHarga != RentangHarga.SEMUA,
                        onClick = { tampilkanDialogHarga = true },
                    )
                }
                if (viewModel.adaFilterAktif) {
                    item {
                        ChipSaring(
                            label = "Reset",
                            ikon = null,
                            aktif = false,
                            onClick = { viewModel.resetFilter() },
                        )
                    }
                }
            }
        }

        // Tarik layar ke bawah untuk mengacak ulang daftar resto.
        PullToRefreshBox(
            isRefreshing = viewModel.menyegarkan,
            onRefresh = { viewModel.segarkan() },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 100.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 0.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_urut_resto_terdekat),
                                contentDescription = "Near Icon",
                                colorFilter = ColorFilter.tint(YumiBlackSubTitle),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Terdekat dari Kamu",
                                color = YumiBlackSubTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Jarak dihitung akurat berdasarkan lokasi GPS saat ini",
                            color = YumiTextDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = Color(0xfffaebdb),
                        shadowElevation = 1.dp,
                        modifier = Modifier.clickable { /* action buka peta */ }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_navbar_peta),
                                contentDescription = "Map",
                                colorFilter = ColorFilter.tint(Color(0xffae3115)),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Buka Peta",
                                color = Color(0xffae3115),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            when (val state = uiState) {
                is NearbyUiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = YumiRed)
                    }
                }

                is NearbyUiState.Error -> {
                    item {
                        ErrorBanner(
                            message = state.message,
                            onRetry = viewModel::refresh,
                        )
                    }
                    items(state.fallback) { resto ->
                        RestoCardBox(resto, viewModel.userLat, viewModel.userLng)
                    }
                }

                is NearbyUiState.Success -> {
                    if (daftarResto.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tidak ada resto yang cocok dengan filter ini.",
                                    color = YumiTextDark,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                    items(daftarResto, key = { it.id }) { resto ->
                        RestoCardBox(
                            resto = resto,
                            userLat = userLat,
                            userLng = userLng,
                            onCardClick = { onRestoClick(resto.id) },
                            onShareClick = { onShareClick(resto.id, resto.name) },
                            onBookmarkClick = { onBookmarkClick(resto.id) },
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * Satu kartu resto. Dipakai untuk data dari Supabase maupun data cadangan
 * offline, jadi tampilannya identik di kedua kasus.
 */
@Composable
private fun RestoCardBox(
    resto: Restaurant,
    userLat: Double,
    userLng: Double,
    onCardClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onBookmarkClick: () -> Unit = {},
) {
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        NearbyRestaurantCardItem(
            // URL dari Storage menang; kalau belum diupload, jatuh ke
            // drawable lokal berdasarkan nama supaya foto tetap muncul.
            imageModel = resto.imageUrl
                ?: resto.localImageRes
                ?: LocalRestoImages.forName(resto.name),
            title = resto.name,
            category = resto.category,
            price = resto.priceText,
            hours = resto.openingHours,
            location = resto.location,
            distance = resto.jarakDari(userLat, userLng),
            rating = resto.ratingText,
            viewers = resto.viewersText,
            tags = resto.tags,
            isBookmarked = Tersimpan.berisi(resto.id),
            onCardClick = onCardClick,
            onShareClick = onShareClick,
            onBookmarkClick = onBookmarkClick,
        )
    }
}

/**
 * Muncul hanya kalau fetch ke Supabase gagal. Daftar di bawahnya tetap
 * terisi data cadangan lokal, jadi layar tidak kosong saat presentasi.
 */
@Composable
private fun ErrorBanner(message: String, onRetry: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xfffdeceb),
        border = BorderStroke(1.dp, Color(0xfff3c9c4)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Gagal memuat dari Supabase",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xffae3115)
            )
            Text(
                text = "Menampilkan data cadangan lokal. $message",
                fontSize = 11.sp,
                color = Color(0xff8a4034),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Coba lagi",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = YumiRed,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clickable { onRetry() }
            )
        }
    }
}

@Composable
fun NearbyRestaurantCardItem(
    imageModel: Any?,
    title: String,
    category: String,
    price: String,
    hours: String,
    location: String,
    distance: String,
    rating: String,
    viewers: String,
    tags: List<String>,
    isBookmarked: Boolean = false,
    onCardClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onBookmarkClick: () -> Unit = {},
) {
    Card(
        shape = RoundedCornerShape(25.dp),
        colors = CardDefaults.cardColors(containerColor = YumiCardCream),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            AsyncImage(
                model = imageModel,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.logo_yumi_transparant),
                error = painterResource(id = R.drawable.logo_yumi_transparant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(Color(0xffede6d5))
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 100.dp)
                    .clip(RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp))
                    .background(YumiCardCream)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = YumiBlackSubTitle,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_bintang_rating),
                            contentDescription = "Rating",
                            colorFilter = ColorFilter.tint(YumiRatingYellow),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = rating,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = YumiRatingYellow
                        )
                    }
                }

                Text(
                    text = category,
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                    color = YumiTextDark
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_harga),
                        contentDescription = "Price",
                        colorFilter = ColorFilter.tint(YumiGreen),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = price,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = YumiGreen
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_jam_buka),
                            contentDescription = "Hours",
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = hours,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = YumiDarkYellow
                        )
                    }

                    Text(
                        text = distance,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = YumiTextDark,
                        textAlign = TextAlign.End,
                        lineHeight = 14.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_location),
                        contentDescription = "Location",
                        colorFilter = ColorFilter.tint(YumiRed),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = location,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = YumiRed,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tags) { tag ->
                        val (bgColor, textColor) = when (tag) {
                            "Halal" -> Pair(YumiGreenBG, YumiGreen)
                            "Aesthetic", "Wi-Fi" -> Pair(YumiBlueBG, YumiBlue)
                            else -> Pair(YumiOrangeBG, YumiOrangeSecondary)
                        }

                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 12.sp,
                                color = textColor,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = YumiCream.copy(alpha = 0.8f),
                shape = CircleShape,
                modifier = Modifier
                    .padding(10.dp)
                    .align(Alignment.TopEnd)
                    .size(32.dp)
                    .clickable { onBookmarkClick() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isBookmarked) {
                        // Sudah disimpan: ikon bookmark terisi (12 x 14.29 dp, #59413C)
                        Image(
                            imageVector = BookmarkTerisi,
                            contentDescription = "Bookmark tersimpan",
                            modifier = Modifier.size(width = 12.dp, height = 14.29.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_bookmark),
                            contentDescription = "Simpan ke bookmark",
                            colorFilter = ColorFilter.tint(YumiTextDark),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 35.dp)
                    .size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_play_video),
                        contentDescription = "Play Video",
                        colorFilter = ColorFilter.tint(YumiCream),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = 60.dp, x = (-10).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = YumiCream.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_viewers),
                            contentDescription = "Viewers",
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = viewers,
                            color = YumiTextDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    color = YumiCream.copy(alpha = 0.85f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(28.dp)
                        .clickable { onShareClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_share),
                            contentDescription = "Share",
                            colorFilter = ColorFilter.tint(YumiTextDark),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 800)
@Composable
private fun HomeNearbyPreview() {
    YumiTheme {
        var currentTab by remember { mutableStateOf("Nearby") }
        if (currentTab == "Nearby") {
            HomeNearby(
                selectedTab = currentTab,
                onTabSelected = { newTab -> currentTab = newTab }
            )
        } else {
            HomeForYou(
                selectedTab = currentTab,
                onTabSelected = { newTab -> currentTab = newTab }
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun ambilLokasiGps(context: android.content.Context, onDapat: (Double, Double) -> Unit) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { loc ->
            if (loc != null) onDapat(loc.latitude, loc.longitude)
        }
}


/** Chip filter yang bisa ditekan; tampil merah saat aktif. */
@Composable
private fun ChipSaring(
    label: String,
    ikon: Int?,
    aktif: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = if (aktif) YumiRed else YumiCardCream,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, if (aktif) YumiRed else Color(0xffede6d5)),
        modifier = Modifier
            .height(32.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (ikon != null) {
                Image(
                    painter = painterResource(id = ikon),
                    contentDescription = label,
                    colorFilter = ColorFilter.tint(if (aktif) YumiCream else Color(0xffae3115)),
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                color = if (aktif) YumiCream else Color(0xffae3115),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
