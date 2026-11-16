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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import org.umn.yumi.R
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.jarakDari
import org.umn.yumi.ui.theme.*

@Composable
fun HomeNearby(
    selectedTab: String = "Nearby",
    onTabSelected: (String) -> Unit = {},
    viewModel: NearbyViewModel = viewModel(),
) {
    val uiState = viewModel.uiState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(YumiCream)
    ) {
        Header()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(YumiCream)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(BorderStroke(1.dp, Color(0xffede6d5)), RoundedCornerShape(14.dp))
                    .background(YumiCardCream)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xffdbf4dc)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_titik_sekarang),
                                contentDescription = "Location Pin",
                                colorFilter = ColorFilter.tint(Color(0xff075b28)),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Titik Kamu Saat Ini",
                                color = Color(0xff59413c),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Senopati",
                                color = Color(0xff59413c),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = Color(0xfffaebdb),
                        shadowElevation = 1.dp,
                        modifier = Modifier.clickable { }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Ubah",
                                color = Color(0xffae3115),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Image(
                                painter = painterResource(id = R.drawable.ic_ubah_lokasi),
                                contentDescription = "Edit",
                                colorFilter = ColorFilter.tint(Color(0xffae3115)),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val filters = listOf("Buka Sekarang", "Rating 4.5+", "Halal", "Harga")
                items(filters) { filter ->
                    val isSelected = when (filter) {
                        "Buka Sekarang" -> filterOpenNow
                        "Rating 4.5+" -> filterRatingHigh
                        "Halal" -> filterHalalOnly
                        "Harga" -> selectedPriceRange != null
                        else -> false
                    }

                    val chipBg = if (isSelected) YumiRed else YumiCardCream
                    val chipText = if (isSelected) YumiCream else Color(0xffae3115)

                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = chipBg,
                        shadowElevation = 1.dp,
                        border = BorderStroke(1.dp, if (isSelected) YumiRed else Color(0xffede6d5)),
                        modifier = Modifier
                            .height(32.dp)
                            .clickable {
                                when (filter) {
                                    "Buka Sekarang" -> filterOpenNow = !filterOpenNow
                                    "Rating 4.5+" -> filterRatingHigh = !filterRatingHigh
                                    "Halal" -> filterHalalOnly = !filterHalalOnly
                                    "Harga" -> {
                                        tempSelectedPriceRange = selectedPriceRange
                                        showPriceDialog = true
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val iconRes = when (filter) {
                                "Buka Sekarang" -> R.drawable.ic_jam_buka
                                "Rating 4.5+" -> R.drawable.ic_bintang_rating
                                "Halal" -> R.drawable.ic_halal
                                else -> R.drawable.ic_harga
                            }
                            Image(
                                painter = painterResource(id = iconRes),
                                contentDescription = filter,
                                colorFilter = ColorFilter.tint(chipText),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (filter == "Harga" && selectedPriceRange != null) selectedPriceRange!! else filter,
                                color = chipText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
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
                        text = "Menampilkan ${filteredIndices.size} tempat makan sesuai filter",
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
                    modifier = Modifier.clickable { onMapClick() }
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

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp)
            ) {
                if (filteredIndices.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tidak ada restoran yang cocok dengan filtermu 🥺",
                                color = YumiTextDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    filteredIndices.forEach { index ->
                        val item = rawNearbyList[index]
                        val details = rawNearbyDetailsList[index]
                        item {
                            NearbyRestaurantCardItem(
                                imageRes = item.first,
                                title = item.second,
                                category = item.third,
                                price = details.price,
                                hours = details.hours,
                                location = details.location,
                                distance = details.distance,
                                rating = details.rating.toString(),
                                viewers = details.viewers,
                                tags = details.tags,
                                isBookmarked = bookmarkedItems.contains(item.second),
                                onCardClick = { onRestoClick(item.second) },
                                onShareClick = { onShareClick(item.second) },
                                onBookmarkClick = { onBookmarkClick(item.second) }
                            )
                        }
                    }
                    items(state.fallback) { resto ->
                        RestoCardBox(resto)
                    }
                }

                is NearbyUiState.Success -> items(state.restos) { resto ->
                    RestoCardBox(resto)
                }
            }
        }
    }

    if (showPriceDialog) {
        val priceOptions = listOf("<50rb", "50rb-100rb", "100rb-250rb", ">250rb")

        AlertDialog(
            onDismissRequest = { showPriceDialog = false },
            title = {
                Text(
                    text = "Pilih Filter Harga",
                    fontWeight = FontWeight.Bold,
                    color = YumiBlackSubTitle,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pilih estimasi budget makan per orang:",
                        fontSize = 12.sp,
                        color = YumiTextDark
                    )

                    priceOptions.forEach { option ->
                        val isSelectedOption = (tempSelectedPriceRange == option)
                        val chipBg = if (isSelectedOption) YumiRed else YumiCardCream
                        val textColor = if (isSelectedOption) YumiCream else YumiTextDark

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, if (isSelectedOption) YumiRed else Color(0xffede6d5)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    tempSelectedPriceRange = if (isSelectedOption) null else option
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = option,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelectedOption) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = YumiRed),
                    onClick = {
                        selectedPriceRange = tempSelectedPriceRange
                        showPriceDialog = false
                    }
                ) {
                    Text("Terapkan", color = YumiCream, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        tempSelectedPriceRange = null
                        selectedPriceRange = null
                        showPriceDialog = false
                    }
                ) {
                    Text("Reset", color = YumiRed)
                }
            },
            containerColor = YumiCream,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

/**
 * Satu kartu resto. Dipakai untuk data dari Supabase maupun data cadangan
 * offline, jadi tampilannya identik di kedua kasus.
 */
@Composable
private fun RestoCardBox(resto: Restaurant) {
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        NearbyRestaurantCardItem(
            // URL dari Storage menang; kalau belum diupload, jatuh ke
            // drawable lokal berdasarkan nama supaya foto tetap muncul.
            imageModel = resto.imageUrl
                ?: resto.localImageRes
                ?: LocalRestoImages.forName(resto.name),
            title = resto.name,
            category = resto.category,
            price = resto.priceRange,
            hours = resto.openingHours,
            location = resto.location,
            distance = resto.jarakDari(),
            rating = resto.ratingText,
            viewers = resto.viewersText,
            tags = resto.tags,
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
    isBookmarked: Boolean,
    onCardClick: () -> Unit,
    onShareClick: () -> Unit,
    onBookmarkClick: () -> Unit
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
                    Image(
                        painter = painterResource(id = R.drawable.ic_bookmark),
                        contentDescription = "Bookmark",
                        colorFilter = ColorFilter.tint(if (isBookmarked) YumiRed else YumiTextDark),
                        modifier = Modifier.size(18.dp)
                    )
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