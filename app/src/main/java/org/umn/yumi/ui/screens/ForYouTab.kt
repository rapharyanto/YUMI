package org.umn.yumi.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.yumi.R
import org.umn.yumi.ui.icons.BookmarkTerisi
import org.umn.yumi.ui.screens.HomeNearby
import org.umn.yumi.ui.theme.*
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.yumi.data.repository.Tersimpan
import org.umn.yumi.ui.components.ChipTag
import org.umn.yumi.ui.components.TopNavBar
import org.umn.yumi.ui.viewmodel.ForYouViewModel

// Bentuk Wave Header dipindah ke ui/components/TopNavBar.kt supaya Beranda,
// Jelajah, Peta, dan Profil memakai header yang benar-benar sama.

@Composable
fun Header(modifier: Modifier = Modifier, onProfilClick: () -> Unit = {}) {
    TopNavBar(modifier = modifier, onProfilClick = onProfilClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeForYou(
    selectedTab: String = "For You",
    onTabSelected: (String) -> Unit = {},
    onRestoClick: (Int) -> Unit = {},
    onSeeAllClick: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onShareClick: (Int, String) -> Unit = { _, _ -> },
    onBookmarkClick: (Int) -> Unit = {},
    onProfilClick: () -> Unit = {},
    // Tombol "Tanya Sekarang!" di banner Voice AI -> halaman Voice AI.
    onVoiceClick: () -> Unit = {},
    viewModel: ForYouViewModel = viewModel(),
) {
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
                            .background(
                                brush = Brush.linearGradient(
                                    0f to YumiRed,
                                    1f to YumiAccentOrange
                                )
                            )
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
                                colorFilter = ColorFilter.tint(YumiCream),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "For You",
                                color = YumiCream,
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
                            .background(Color.Transparent)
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
                                colorFilter = ColorFilter.tint(YumiRed),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Nearby",
                                color = YumiRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        val kartu = viewModel.kartu

        // ---------------------------------------------------- infinite scroll
        // Begitu kartu ke-3 dari belakang mulai terlihat, satu putaran acak
        // baru ditambahkan di bawah. Putaran berikutnya mengacak ulang SELURUH
        // katalog, jadi urutannya tidak pernah terasa mengulang pola yang sama.
        val hampirDasar by remember(listState) {
            derivedStateOf {
                val info = listState.layoutInfo
                val terakhir = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
                info.totalItemsCount > 0 && terakhir >= info.totalItemsCount - 3
            }
        }
        LaunchedEffect(hampirDasar) {
            if (hampirDasar) viewModel.tambahPutaran()
        }

        // Tarik layar ke bawah untuk mengacak ulang rekomendasi dari database.
        PullToRefreshBox(
            isRefreshing = viewModel.menyegarkan,
            onRefresh = { viewModel.acak(segarkan = true) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 100.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.linearGradient(
                                        0f to YumiAccentOrange,
                                        1f to YumiRed
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_voice_mode),
                                            contentDescription = "Voice Mode",
                                            colorFilter = ColorFilter.tint(YumiCream),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "VOICE AI SIAP BANTU",
                                            color = YumiNeutralGrey,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Text(
                                        text = "“Cari makanan viral Blok M di bawah 50rb!”",
                                        color = YumiCream,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 22.sp
                                    )

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Surface(
                                        onClick = onVoiceClick,
                                        shape = RoundedCornerShape(100.dp),
                                        color = YumiCream,
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_mic_ai),
                                                contentDescription = "Mic AI",
                                                colorFilter = ColorFilter.tint(YumiRed),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Tanya Sekarang!",
                                                color = YumiRed,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Image(
                                    painter = painterResource(id = R.drawable.yumi_mikirmakanan),
                                    contentDescription = "Mascot AI",
                                    modifier = Modifier.size(140.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 0.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fire),
                                contentDescription = "Fire Icon",
                                colorFilter = ColorFilter.tint(YumiAccentOrange),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Eksplor Tanpa Batas",
                                color = YumiBlackSubTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Scroll untuk menemukan tempat makan hits!",
                            color = YumiTextDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = "Lihat Semua",
                        color = YumiRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable { onSeeAllClick() }
                    )
                }
            }

            if (viewModel.memuat && kartu.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = YumiRed)
                    }
                }
            }

            viewModel.pesanError?.let { pesan ->
                item {
                    Text(
                        text = "Gagal memuat dari database: $pesan",
                        color = YumiRed,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Kartu resto. Sengaja TANPA `key` unik: resto yang sama memang
            // boleh muncul lagi di putaran berikutnya (infinite scroll).
            items(kartu) { k ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    RestaurantCardItem(
                        imageRes = k.gambar,
                        title = k.judul,
                        category = k.subjudul,
                        price = k.detail.price,
                        hours = k.detail.hours,
                        location = k.detail.location,
                        distance = k.detail.distance,
                        rating = k.detail.rating,
                        viewers = k.detail.viewers,
                        tags = k.detail.tags,
                        isBookmarked = Tersimpan.berisi(k.resto.id),
                        onCardClick = { onRestoClick(k.resto.id) },
                        onShareClick = { onShareClick(k.resto.id, k.resto.name) },
                        onBookmarkClick = { onBookmarkClick(k.resto.id) }
                    )
                }
            }
        }
        }
    }
}



@Composable
fun RestaurantCardItem(
    imageRes: Int,
    title: String,
    category: String,
    price: String,
    hours: String,
    location: String,
    distance: String,
    rating: String,
    viewers: String,
    tags: List<String>,
    isBookmarked: Boolean,
    onCardClick: () -> Unit,
    onShareClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(25.dp),
        // Putih, bukan krem: background Beranda sudah beige (YumiCream), jadi
        // kartu krem nyaris menyatu dan batas kartunya hilang.
        colors = CardDefaults.cardColors(containerColor = Color.White),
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
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 100.dp)
                    .clip(RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp))
                    .background(Color.White)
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
                        color = YumiTextDark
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
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Chip tag. Warnanya diatur di satu tempat
                // (ui/components/ChipTag.kt) supaya tag yang sama tidak pernah
                // beda warna antara For You, Nearby, dan layar lain.
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tags) { tag -> ChipTag(tag) }
                }
            }

            Surface(
                color = YumiOrangeSecondary,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .padding(10.dp)
                    .align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_viral),
                        contentDescription = "Viral",
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Viral",
                        color = YumiCream,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Tombol Bookmark interaktif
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

                // Tombol Share interaktif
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
private fun HomeForYouPreview() {
    YumiTheme {
        var currentTab by remember { mutableStateOf("For You") }
        if (currentTab == "For You") {
            HomeForYou(
                selectedTab = currentTab,
                onTabSelected = { newTab -> currentTab = newTab }
            )
        } else {
            HomeNearby(
                selectedTab = currentTab,
                onTabSelected = { newTab -> currentTab = newTab }
            )
        }
    }
}