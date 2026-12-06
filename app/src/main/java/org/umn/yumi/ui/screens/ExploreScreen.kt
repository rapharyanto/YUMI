package org.umn.yumi.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.yumi.R
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.ui.components.BottomNavigationBar
import org.umn.yumi.ui.screens.homepage.LocalRestoImages
import org.umn.yumi.ui.theme.YumiBorder
import org.umn.yumi.ui.theme.YumiCardCream
import org.umn.yumi.ui.theme.YumiCream
import org.umn.yumi.ui.theme.YumiMutedText
import org.umn.yumi.ui.theme.YumiRatingYellow
import org.umn.yumi.ui.theme.YumiRed
import org.umn.yumi.ui.theme.YumiTextDark
import org.umn.yumi.ui.viewmodel.ExploreViewModel

/**
 * Halaman Jelajah.
 *
 * Isinya SELURUH resto dari tabel `restaurants` (bukan data contoh), dan
 * kotak pencarian menyaring katalog penuh itu: nama, kategori, alamat, lokasi,
 * maupun tag.
 */
@Composable
fun ExploreScreen(
    onNavigate: (String) -> Unit = {},
    onBukaResto: (Int) -> Unit = {},
    onProfilClick: () -> Unit = {},
    viewModel: ExploreViewModel = viewModel(),
) {
    val query = viewModel.query
    val daftar = viewModel.tersaring

    Scaffold(
        containerColor = YumiCream,
        bottomBar = {
            BottomNavigationBar(
                selectedMenu = "jelajah",
                onMenuSelected = { menu ->
                    when (menu) {
                        "beranda" -> onNavigate("home")
                        "jelajah" -> onNavigate("explore")
                        "peta" -> onNavigate("map")
                        "profil" -> onNavigate("profile")
                        "voice_ai" -> onNavigate("voice")
                    }
                }
            )
        }
    ) { innerPadding ->
        // imePadding() mengangkat daftar resto ke atas keyboard, jadi isi
        // list tidak tertutup saat user mengetik di kotak pencarian.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(YumiCream)
                .imePadding()
        ) {
            ExploreTopBar(onProfilClick = onProfilClick)

            Column(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = 10.dp
                )
            ) {
                Text(
                    text = "Jelajah Kuliner",
                    color = YumiTextDark,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(Modifier.height(3.dp))

                Text(
                    text = "Cari dari ${viewModel.daftar.size} resto di Gading Serpong.",
                    color = YumiMutedText,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(12.dp))

                KotakPencarian(
                    query = query,
                    onQueryChange = viewModel::ubahQuery,
                    onKosongkan = viewModel::kosongkanQuery
                )
            }

            if (query.isNotBlank()) {
                Text(
                    text = "${daftar.size} hasil untuk \"$query\"",
                    color = YumiMutedText,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 18.dp, bottom = 6.dp)
                )
            }

            when {
                viewModel.memuat && daftar.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = YumiRed)
                    }
                }

                daftar.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("⌕", color = YumiRed, fontSize = 34.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Resto tidak ditemukan",
                                color = YumiTextDark,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Coba kata kunci lain, bro.",
                                color = YumiMutedText,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 2.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items(daftar, key = { it.id }) { resto ->
                            KartuRestoJelajah(
                                r = resto,
                                onClick = { onBukaResto(resto.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Header merah: logo YUMI, lokasi Gading Serpong, dan foto profil user. */
@Composable
private fun ExploreTopBar(onProfilClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                YumiRed,
                RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_yumi_transparant),
            contentDescription = "LOGO YUMI",
            modifier = Modifier.size(54.dp)
        )

        Spacer(Modifier.width(4.dp))

        Surface(
            shape = RoundedCornerShape(100.dp),
            color = YumiCream,
            modifier = Modifier.height(34.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_location),
                    contentDescription = "Location Icon",
                    colorFilter = ColorFilter.tint(YumiRed),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Gading Serpong",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = YumiTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.weight(1f))

        AvatarPengguna(ukuran = 36.dp, onClick = onProfilClick)
    }
}

/** Kotak pencarian. Tanpa tombol garis tiga; ada tombol hapus saat terisi. */
@Composable
private fun KotakPencarian(
    query: String,
    onQueryChange: (String) -> Unit,
    onKosongkan: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .border(1.dp, Color(0xFFECE3CF), RoundedCornerShape(24.dp)),
        color = Color.White,
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "⌕", color = YumiTextDark, fontSize = 24.sp)

            Spacer(Modifier.width(9.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Cari nama resto, kategori, atau alamat...",
                        fontSize = 12.sp,
                        color = YumiMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp, color = YumiTextDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFAEBDB))
                        .clickable { onKosongkan() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "✕", color = YumiRed, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun KartuRestoJelajah(r: Restaurant, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = YumiCardCream),
        border = androidx.compose.foundation.BorderStroke(1.dp, YumiBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = gambarResto(r)),
                    contentDescription = r.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = YumiRatingYellow,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = r.ratingText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = YumiTextDark
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = r.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = YumiTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${r.category} • ${r.location}",
                    fontSize = 11.sp,
                    color = YumiMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = r.address ?: "Alamat belum tersedia",
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = YumiMutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = r.priceText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = YumiRed
                    )

                    Spacer(Modifier.weight(1f))

                    if (r.isHalal) {
                        Surface(
                            color = Color(0xFFE2F1DF),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Text(
                                text = "Halal",
                                fontSize = 9.sp,
                                color = Color(0xFF34734B),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * `image_url` di database masih NULL, jadi foto memakai drawable lokal
 * berdasarkan nama resto.
 */
private fun gambarResto(r: Restaurant): Int =
    r.localImageRes
        ?: LocalRestoImages.forName(r.name)
        ?: when (r.category) {
            "Kafe" -> R.drawable.kopi_nako_food
            "Cepat Saji" -> R.drawable.bakso_food
            else -> R.drawable.nasi_padang
        }
