package org.umn.yumi.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.yumi.R
import org.umn.yumi.data.model.JamBuka
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.model.fotoGedungModel
import org.umn.yumi.data.model.fotoMenuPetaModel
import org.umn.yumi.data.model.haversineKm
import org.umn.yumi.data.repository.Tersimpan
import org.umn.yumi.ui.theme.OnSurface
import org.umn.yumi.ui.theme.OnSurfaceVariant
import org.umn.yumi.ui.theme.PrimaryAccent
import org.umn.yumi.ui.theme.PrimaryContainer
import org.umn.yumi.ui.theme.SecondaryGreen
import org.umn.yumi.ui.theme.SurfaceContainerLow
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// ------------------------------------------------------------------ palet
private val PeganganAbu = Color(0xFFE1BFB8)   // handle bar
private val BintangEmas = Color(0xFFD78900)   // ikon bintang
private val FotoKosong = Color(0xFFF1EBFF)    // latar tile foto kosong
private val TutupMerah = Color(0xFFBA1A1A)

/**
 * Sheet detail resto untuk Peta Page fase DETAIL.
 *
 * Muncul saat user mengetuk salah satu pin di peta. Susunannya mengikuti CSS
 * "Main - Bottom Sheet Detail Restoran":
 *
 *   handle bar -> nama resto -> rating + bintang -> kategori · harga · waktu
 *   tempuh -> status buka -> 4 tombol pil -> bento foto (1 besar + 2 kecil)
 *
 * Semua angka berasal dari database + posisi user, bukan karangan:
 *  - nama, kategori, harga, rating, jam buka, foto  -> tabel `restaurants`
 *  - jarak & waktu tempuh -> haversine(posisi user, koordinat resto)
 *  - status "Buka · Tutup 22.00" -> parser `JamBuka`
 */
@Composable
fun SheetDetailResto(
    resto: Restaurant,
    userLat: Double,
    userLng: Double,
    onRute: () -> Unit,
    onDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Hitung ulang hanya kalau resto atau posisi user berubah.
    val statusBuka = remember(resto.id, resto.openingHours) {
        JamBuka.teksStatus(resto.openingHours)
    }
    val sedangBuka = remember(resto.id, resto.openingHours) {
        JamBuka.sedangBuka(resto.openingHours)
    }
    val menitTempuh = remember(resto.id, userLat, userLng) {
        val lat = resto.lat
        val lng = resto.lng
        if (lat == null || lng == null) {
            null
        } else {
            // Rata-rata kecepatan kota 25 km/jam; dibulatkan ke atas, minimal 1 menit.
            max(1, (haversineKm(userLat, userLng, lat, lng) / 25.0 * 60.0).roundToInt())
        }
    }
    val jarakTeks = remember(resto.id, userLat, userLng) {
        val lat = resto.lat
        val lng = resto.lng
        if (lat == null || lng == null) {
            null
        } else {
            val km = haversineKm(userLat, userLng, lat, lng)
            if (km < 1.0) {
                "±" + (km * 1000).roundToInt() + " m"
            } else {
                "±" + String.format(Locale.US, "%.1f km", km)
            }
        }
    }
    // Tombol simpan memakai Tersimpan (SharedPreferences + tabel `bookmarks`).
    var tersimpan by remember(resto.id) { mutableStateOf(Tersimpan.berisi(resto.id)) }

    // Sheet harus selalu mulai dari paling atas (handle + nama resto) setiap
    // kali resto berganti; tanpa ini Compose bisa mempertahankan posisi scroll
    // lama sehingga judul resto tidak terlihat.
    val gulir = rememberScrollState()
    LaunchedEffect(resto.id) { gulir.scrollTo(0) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        color = Color.White,
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(gulir)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        ) {
            // ---------------------------------------------------- handle bar
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(PeganganAbu)
                )
            }
            Spacer(Modifier.height(12.dp))

            // ------------------------------------------------ nama & rating
            Text(
                text = resto.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.22).sp,
                lineHeight = 28.sp,
                color = OnSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = resto.ratingText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    repeat(5) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = BintangEmas,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                // `viewers` masih 0 di seluruh database, jadi kurung ini hanya
                // muncul kalau datanya benar-benar ada.
                if (resto.viewers > 0) {
                    Text(
                        text = "(${resto.viewersText})",
                        fontSize = 14.sp,
                        color = OnSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            // ------------------------------- kategori · harga · waktu tempuh
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = resto.category,
                    fontSize = 14.sp,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text("·", fontSize = 14.sp, color = OnSurfaceVariant)
                Text(
                    text = resto.priceText,
                    fontSize = 14.sp,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                )
                if (menitTempuh != null) {
                    Text("·", fontSize = 14.sp, color = OnSurfaceVariant)
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "$menitTempuh mnt",
                        fontSize = 14.sp,
                        color = OnSurfaceVariant,
                    )
                }
            }
            if (jarakTeks != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$jarakTeks dari lokasimu",
                    fontSize = 12.sp,
                    color = OnSurfaceVariant.copy(alpha = 0.8f),
                )
            }

            // ------------------------------------------------- status buka
            if (statusBuka != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = statusBuka,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sedangBuka == true) SecondaryGreen else TutupMerah,
                )
            }

            Spacer(Modifier.height(12.dp))

            // -------------------------------------------- 4 tombol aksi pil
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    TombolPil(
                        label = "Rute",
                        ikon = { Icon(Icons.Filled.Directions, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                        warnaIsi = PrimaryContainer,
                        warnaTeks = Color.White,
                        onClick = onRute,
                    )
                }
                item {
                    TombolPil(
                        label = "Detail",
                        ikon = {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = onDetail,
                    )
                }
                item {
                    TombolPil(
                        label = if (tersimpan) "Tersimpan" else "Simpan",
                        ikon = {
                            Icon(
                                imageVector = Icons.Filled.BookmarkBorder,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = { tersimpan = Tersimpan.alihkan(resto.id) },
                    )
                }
                item {
                    TombolPil(
                        label = "Bagikan",
                        ikon = {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = PrimaryAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            val teks = buildString {
                                append(resto.name)
                                append(" — ")
                                append(resto.category)
                                resto.lat?.let { la ->
                                    resto.lng?.let { ln ->
                                        append("\nhttps://www.google.com/maps/search/?api=1&query=$la,$ln")
                                    }
                                }
                            }
                            val kirim = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, teks)
                            }
                            context.startActivity(Intent.createChooser(kirim, "Bagikan resto"))
                        },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ------------------------------------------------ bento foto
            // Tile BESAR di kiri  = "Foto Gedung" (sumber tunggal: sama persis
            //                       dengan kartu For You, Nearby, header Detail,
            //                       dan Tempat Tersimpan di Profil).
            // Dua tile kecil kanan = foto menu ke-1 & ke-2 dari tab
            //                       "Menu Populer" halaman Detail Resto.
            val fotoGedung: Any = resto.fotoGedungModel
            val fotoMenuPeta = resto.fotoMenuPetaModel
            val menuPertama: Any = fotoMenuPeta.getOrElse(0) { fotoGedung }
            val menuKedua: Any = fotoMenuPeta.getOrElse(1) { fotoGedung }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(224.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FotoResto(
                    model = fotoGedung,
                    deskripsi = "Foto gedung ${resto.name}",
                    perataan = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                )
                Column(
                    modifier = Modifier.width(112.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FotoResto(
                        model = menuPertama,
                        deskripsi = "Foto menu 1 ${resto.name}",
                        perataan = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                    FotoResto(
                        model = menuKedua,
                        deskripsi = "Foto menu 2 ${resto.name}",
                        perataan = Alignment.BottomCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

/** Tombol pil pada baris aksi: coral untuk aksi utama, ungu muda untuk sisanya. */
@Composable
private fun TombolPil(
    label: String,
    ikon: @Composable () -> Unit,
    onClick: () -> Unit,
    warnaIsi: Color = SurfaceContainerLow,
    warnaTeks: Color = OnSurface,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9999.dp),
        color = warnaIsi,
        border = if (warnaIsi == SurfaceContainerLow) {
            BorderStroke(1.dp, Color(0x66E1BFB8))
        } else {
            null
        },
        shadowElevation = if (warnaIsi == PrimaryContainer) 2.dp else 0.dp,
        modifier = Modifier.height(40.dp),
    ) {
        Row(
            // 12dp (bukan 16dp seperti CSS) supaya keempat tombol muat
            // sebaris di layar 360dp tanpa harus digeser.
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ikon()
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.14.sp,
                color = warnaTeks,
                maxLines = 1,
            )
        }
    }
}

/** Tile foto bento: model gambar sama dengan kartu Nearby/FYP. */
@Composable
private fun FotoResto(
    model: Any?,
    deskripsi: String,
    perataan: Alignment,
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = model,
        contentDescription = deskripsi,
        contentScale = ContentScale.Crop,
        alignment = perataan,
        placeholder = painterResource(id = R.drawable.logo_yumi_transparant),
        error = painterResource(id = R.drawable.logo_yumi_transparant),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FotoKosong),
    )
}
