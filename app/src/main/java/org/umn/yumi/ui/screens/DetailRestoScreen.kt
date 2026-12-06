package org.umn.yumi.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import coil.compose.AsyncImage
import org.umn.yumi.R
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.yumi.data.model.ItemMenuPopuler
import org.umn.yumi.data.model.RestoDetailData
import org.umn.yumi.data.model.Ulasan
import org.umn.yumi.ui.components.ChipTag
import org.umn.yumi.ui.viewmodel.DetailViewModel

private val RestoRed = Color(0xFFA51C1C)
private val RestoDarkRed = Color(0xFF7D1515)
private val RestoCream = Color(0xFFFFFBEB)
private val RestoText = Color(0xFF3D2923)
private val RestoMuted = Color(0xFF806F63)
private val RestoBorder = Color(0xFFECE3CF)
private val RestoGreen = Color(0xFFE2F1DF)
private val RestoGreenText = Color(0xFF34734B)
private val RestoWhite = Color(0xFFFFFFFF)
private val RestoSoftRed = Color(0xFFF8E8E1)

// Glyph "⌖" (U+2316) dan "◷" (U+25F7) tidak ada di Roboto, jadi digambar oleh
// font fallback simbol yang ink-nya lebih kecil dari em-box. Dinaikkan dari
// 15.sp supaya tinggi ink-nya setara "Rp" 15.sp (±31 px di layar 440 dpi).
// Detail alasannya ada di komentar RestoInfoLine().
private val IkonLokasiSize = 21.sp
private val IkonJamSize = 27.sp



@Composable
fun DetailRestoScreen(
    restoId: Int,
    onBack: () -> Unit = {},
    onBukaRute: (Int) -> Unit = {},
    onBagikan: (String) -> Unit = {},
    tersimpan: Boolean = false,
    onBookmark: () -> Unit = {},
    viewModel: DetailViewModel = viewModel(),
) {
    var selectedTab by viewModel::selectedTab
    var tampilUlasan by remember { mutableStateOf(false) }

    // Jarak dihitung dari posisi user saat ini (GPS), bukan angka karangan.
    val posisi = rememberPosisiUser()
    LaunchedEffect(restoId, posisi.lat, posisi.lng) {
        viewModel.muat(restoId, posisi.lat, posisi.lng)
    }

    val resto = viewModel.resto
    // Dipakai tombol "Hubungi Resto" untuk membuka aplikasi telepon.
    val konteks = LocalContext.current

    // Selama data dari Supabase belum turun, tampilkan indikator — bukan
    // resto contoh seperti versi lama.
    if (resto == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RestoCream),
            contentAlignment = Alignment.Center
        ) {
            if (viewModel.memuat) {
                CircularProgressIndicator(color = RestoRed)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = viewModel.pesanGalat ?: "Restoran tidak ditemukan",
                        color = RestoText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Kembali",
                        color = RestoRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onBack() }
                    )
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = RestoCream,
        bottomBar = {
            Surface(
                color = RestoWhite,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Kisaran harga",
                            color = RestoMuted,
                            fontSize = 10.sp
                        )

                        Spacer(Modifier.height(3.dp))

                        Text(
                            text = resto.priceRange.substringBefore("/"),
                            color = RestoText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(46.dp)
                            .clickable { onBukaRute(restoId) },
                        color = RestoRed,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⌖",
                                color = RestoWhite,
                                fontSize = 19.sp
                            )

                            Spacer(Modifier.width(7.dp))

                            Text(
                                text = "Buka Rute",
                                color = RestoWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RestoRed)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { onBack() },
                        color = Color.White.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "‹",
                                color = RestoWhite,
                                fontSize = 30.sp
                            )
                        }
                    }

                    Spacer(Modifier.width(11.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "YUMI",
                            color = RestoWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp
                        )

                        Text(
                            text = "Detail restoran",
                            color = RestoWhite.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }

                    RestoHeaderAction(
                        icon = "↗",
                        onClick = { onBagikan(resto.name) }
                    )

                    Spacer(Modifier.width(8.dp))

                    RestoHeaderAction(
                        icon = if (tersimpan) "♥" else "♡",
                        onClick = onBookmark
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            RestoRed,
                            RoundedCornerShape(
                                bottomStart = 24.dp,
                                bottomEnd = 24.dp
                            )
                        )
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 18.dp
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(226.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        // Foto Gedung — sumbernya sama dengan kartu For You,
                        // Nearby, bento Peta, dan Tempat Tersimpan di Profil.
                        AsyncImage(
                            model = resto.fotoGedungModel,
                            contentDescription = resto.name,
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(id = R.drawable.logo_yumi_transparant),
                            error = painterResource(id = R.drawable.logo_yumi_transparant),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 16.dp
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = resto.name,
                                color = RestoText,
                                fontSize = 22.sp,
                                lineHeight = 27.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(Modifier.height(5.dp))

                            Text(
                                text = resto.category,
                                color = RestoMuted,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Surface(
                            color = Color(0xFFFFE8B7),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = 11.dp,
                                    vertical = 8.dp
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "★ ${resto.rating}",
                                    color = Color(0xFF805416),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = "Rating",
                                    color = Color(0xFF805416),
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    RestoInfoLine(
                        icon = "⌖",
                        title = resto.location,
                        subtitle = resto.distance,
                        iconSize = IkonLokasiSize
                    )

                    Spacer(Modifier.height(10.dp))

                    RestoInfoLine(
                        icon = "◷",
                        title = resto.openingHours,
                        subtitle = "Jam operasional",
                        iconSize = IkonJamSize
                    )

                    Spacer(Modifier.height(10.dp))

                    RestoInfoLine(
                        icon = "Rp",
                        title = resto.priceRange,
                        subtitle = "Estimasi biaya per orang"
                    )

                    Spacer(Modifier.height(14.dp))

                    // Dulu isinya tiga chip statis ("● Buka", "✓ Info restoran",
                    // "★ Favorit foodies") yang sama untuk SEMUA resto. Sekarang
                    // diambil dari kolom `restaurants.tags` — jadi tiap resto
                    // menampilkan ciri khasnya sendiri (Halal, jam buka, jenis
                    // kuliner, suasana). Warnanya pakai ChipTag yang sama dengan
                    // Beranda & Jelajah supaya tag yang sama tidak beda warna.
                    if (resto.tags.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            resto.tags.forEach { tag -> ChipTag(tag = tag) }
                        }
                    }

                    Spacer(Modifier.height(17.dp))

                    // Tombol "Arahkan Rute" dihapus: aksinya identik dengan
                    // "Buka Rute" di header (dua-duanya membuka halaman rute),
                    // jadi cuma bikin bingung. "Hubungi Resto" sekarang mengisi
                    // lebar penuh.
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(45.dp)
                            .border(
                                1.dp,
                                RestoBorder,
                                RoundedCornerShape(13.dp)
                            )
                            .clickable {
                                val nomor = resto.phone.orEmpty()
                                    .filter { it.isDigit() || it == '+' }
                                if (nomor.isBlank()) {
                                    Toast.makeText(
                                        konteks,
                                        "Nomor telepon resto ini belum tersedia",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    // ACTION_DIAL membuka aplikasi telepon dengan
                                    // nomor SUDAH terisi; panggilannya tetap
                                    // ditekan user sendiri. Karena aplikasi tidak
                                    // menelepon langsung, izin CALL_PHONE tidak
                                    // diperlukan dan Play Store tidak protes.
                                    val niat = Intent(
                                        Intent.ACTION_DIAL,
                                        Uri.parse("tel:$nomor")
                                    )
                                    try {
                                        konteks.startActivity(niat)
                                    } catch (e: ActivityNotFoundException) {
                                        Toast.makeText(
                                            konteks,
                                            "Tidak ada aplikasi telepon di perangkat ini",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                        color = RestoWhite,
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "☎",
                                color = RestoRed,
                                fontSize = 15.sp
                            )

                            Spacer(Modifier.width(6.dp))

                            Text(
                                text = "Hubungi Resto",
                                color = RestoText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(Modifier.height(9.dp))

                    Text(
                        text = "${resto.penonton}  •  Lihat info",
                        color = RestoRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            selectedTab = "Review & Foto"
                        }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 16.dp,
                            vertical = 5.dp
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(RestoWhite)
                        .border(
                            1.dp,
                            RestoBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    viewModel.tabs.forEach { tab ->
                        val selected = selectedTab == tab

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = tab },
                            color = if (selected) RestoRed else Color.Transparent,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(
                                    horizontal = 3.dp,
                                    vertical = 11.dp
                                ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab,
                                    color = if (selected) RestoWhite else RestoMuted,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 15.dp
                    )
                ) {
                    Text(
                        text = when (selectedTab) {
                            "Review & Foto" -> "Cerita dari Foodies"
                            "Info Lengkap" -> "Informasi Restoran"
                            else -> "Menu Favorit Foodies"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = RestoText
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        text = when (selectedTab) {
                            "Review & Foto" ->
                                "Pengalaman pengunjung yang bisa jadi referensi."
                            "Info Lengkap" ->
                                "Detail penting sebelum kamu berkunjung."
                            else ->
                                "Rekomendasi menu yang layak kamu coba."
                        },
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = RestoMuted
                    )

                    Spacer(Modifier.height(13.dp))

                    when (selectedTab) {
                        "Menu Populer" -> {
                            RestoMenuCard(resto = resto)
                        }

                        "Review & Foto" -> {
                            Column(modifier = Modifier.fillMaxWidth()) {

                                // Ringkasan rating dari database + tombol tulis ulasan.
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = RestoWhite
                                    ),
                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = 1.dp
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(15.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "★ ${resto.rating}",
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF805416)
                                            )

                                            Text(
                                                text = if (viewModel.ulasan.isEmpty()) {
                                                    "Belum ada ulasan dari user"
                                                } else {
                                                    val rata = viewModel.rataUlasan ?: 0.0
                                                    "${viewModel.ulasan.size} ulasan user • rata-rata " +
                                                        String.format("%.1f", rata)
                                                },
                                                fontSize = 10.sp,
                                                color = RestoMuted
                                            )
                                        }

                                        Surface(
                                            color = RestoRed,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.clickable { tampilUlasan = true }
                                        ) {
                                            Text(
                                                text = "Tulis Ulasan",
                                                color = RestoWhite,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(
                                                    horizontal = 14.dp,
                                                    vertical = 9.dp
                                                )
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                when {
                                    viewModel.memuatUlasan -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 18.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = RestoRed,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    viewModel.ulasan.isEmpty() -> {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = RestoWhite
                                            ),
                                            elevation = CardDefaults.cardElevation(
                                                defaultElevation = 1.dp
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Text(
                                                    text = "Belum ada ulasan",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RestoText
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = "Jadilah yang pertama mengulas resto ini. " +
                                                        "Tekan tombol Tulis Ulasan di atas.",
                                                    fontSize = 11.sp,
                                                    lineHeight = 16.sp,
                                                    color = RestoMuted
                                                )
                                            }
                                        }
                                    }

                                    else -> {
                                        viewModel.ulasan.forEach { ulasan ->
                                            KartuUlasan(ulasan)
                                            Spacer(Modifier.height(8.dp))
                                        }
                                    }
                                }

                                if (tampilUlasan) {
                                    DialogTulisUlasan(
                                        mengirim = viewModel.mengirimUlasan,
                                        onTutup = { tampilUlasan = false },
                                        onKirim = { bintang, komentar ->
                                            viewModel.kirimUlasan(
                                                restoId = resto.id,
                                                rating = bintang,
                                                komentar = komentar
                                            ) { sukses ->
                                                if (sukses) tampilUlasan = false
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        else -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = RestoWhite
                                ),
                                elevation = CardDefaults.cardElevation(
                                    defaultElevation = 1.dp
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    RestoInfoLine(
                                        icon = "⌖",
                                        title = resto.name,
                                        subtitle = resto.location,
                                        iconSize = IkonLokasiSize
                                    )

                                    Spacer(Modifier.height(15.dp))

                                    RestoInfoLine(
                                        icon = "◷",
                                        title = "Jam operasional",
                                        subtitle = resto.openingHours,
                                        iconSize = IkonJamSize
                                    )

                                    Spacer(Modifier.height(15.dp))

                                    RestoInfoLine(
                                        icon = "Rp",
                                        title = "Kisaran harga",
                                        subtitle = resto.priceRange
                                    )

                                    Spacer(Modifier.height(15.dp))

                                    RestoInfoLine(
                                        icon = "★",
                                        title = "Rating ${resto.rating}/5",
                                        subtitle = resto.penonton,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestoHeaderAction(
    icon: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(34.dp)
            .clickable(onClick = onClick),
        color = Color.White.copy(alpha = 0.14f),
        shape = CircleShape
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = icon,
                color = RestoWhite,
                fontSize = 18.sp
            )
        }
    }
}

@Composable
private fun RestoInfoLine(
    icon: String,
    title: String,
    subtitle: String,
    // Ukuran glyph ikon. 15.sp pas untuk glyph yang menggambar penuh
    // di em-box ("Rp", "★"), tapi TIDAK untuk "⌖" dan "◷": dua glyph itu
    // dilayani font fallback simbol (Noto Sans Symbols) yang ink-nya cuma
    // ~0.5-0.7 em, jadi di 15.sp kelihatan kecil di sebelah "Rp".
    // Terukur di layar 440 dpi: ⌖ = 22 px, ◷ = 16 px, sedangkan "Rp" = 31 px.
    // Call site "⌖" & "◷" menaikkan nilainya supaya tinggi ink-nya ~31 px juga.
    iconSize: TextUnit = 15.sp
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            color = RestoSoftRed,
            shape = RoundedCornerShape(11.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = icon,
                    color = RestoRed,
                    fontSize = iconSize,
                    // Line height dikunci ke ukuran font supaya glyph besar
                    // tidak bikin kotak teks lebih tinggi dari Surface 36.dp.
                    lineHeight = iconSize,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                color = RestoText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = subtitle,
                color = RestoMuted,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RestoStatusChip(
    text: String,
    background: Color,
    foreground: Color
) {
    Surface(
        color = background,
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 7.dp
            ),
            maxLines = 1
        )
    }
}

/**
 * Satu baris "Menu Populer": foto kecil + nama menu + perkiraan harga.
 *
 * Nomor kecil di pojok foto bukan hiasan: nomor 1 dan 2 menandai foto yang
 * juga tampil sebagai dua tile kecil di bento foto halaman Peta.
 */
@Composable
private fun BarisMenu(
    item: ItemMenuPopuler,
    namaResto: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RestoSoftRed.copy(alpha = 0.35f))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(RestoSoftRed)
        ) {
            AsyncImage(
                model = item.foto,
                contentDescription = "${item.nama} di $namaResto",
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.logo_yumi_transparant),
                error = painterResource(id = R.drawable.logo_yumi_transparant),
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp),
                color = Color(0xCC3D2923),
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    text = "${item.nomor}",
                    color = RestoWhite,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(Modifier.weight(1f)) {
            Text(
                text = item.nama,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = RestoText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = item.harga,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = RestoRed
            )
        }
    }
}

@Composable
private fun RestoMenuCard(
    resto: RestoDetailData
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = RestoWhite
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // --------------------------------------------------- menu populer
            // Sumbernya kolom `menu_foto` (array URL foto di Supabase Storage).
            // Urutan dipakai apa adanya: foto ke-1 dan ke-2 juga tampil sebagai
            // dua tile kecil di bento foto halaman Peta.
            val daftarMenu = resto.daftarMenuPopuler

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Menu populer",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = RestoText
                )

                Spacer(Modifier.weight(1f))

                Text(
                    text = "${daftarMenu.size} menu",
                    fontSize = 10.sp,
                    color = RestoMuted
                )
            }

            Spacer(Modifier.height(8.dp))

            // List ke bawah: satu card per menu. Nama menu diambil dari nama
            // file fotonya, harganya perkiraan (lihat FotoResto.hargaPerkiraan).
            if (daftarMenu.isEmpty()) {
                Text(
                    text = "Foto menu resto ini belum tersedia.",
                    fontSize = 11.sp,
                    color = RestoMuted
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    daftarMenu.forEach { item ->
                        BarisMenu(item = item, namaResto = resto.name)
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "*Harga perkiraan, bukan daftar harga resmi resto.",
                    fontSize = 9.sp,
                    color = RestoMuted
                )
            }

            Spacer(Modifier.height(13.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Kisaran harga",
                        fontSize = 11.sp,
                        color = RestoMuted
                    )

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = resto.priceRange,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RestoRed
                    )

                    Spacer(Modifier.height(8.dp))

                    RestoStatusChip(
                        text = if (resto.isHalal) "✓ Halal" else "Halal belum terverifikasi",
                        background = if (resto.isHalal) RestoGreen else RestoSoftRed,
                        foreground = if (resto.isHalal) RestoGreenText else RestoRed
                    )
                }
            }

            if (resto.tags.isNotEmpty()) {
                Spacer(Modifier.height(13.dp))

                Text(
                    text = "Ciri khas & fasilitas",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = RestoText
                )

                Spacer(Modifier.height(7.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    resto.tags.forEach { tag ->
                        RestoStatusChip(
                            text = tag,
                            background = RestoSoftRed,
                            foreground = RestoRed
                        )
                    }
                }
            }
        }
    }
}


@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DetailRestoScreenPreview() {
    DetailRestoScreen(
        restoId = 1,
        onBack = {}
    )
}


/** Satu kartu ulasan user untuk resto ini. */
@Composable
private fun KartuUlasan(u: Ulasan) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RestoWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(32.dp),
                    color = RestoSoftRed,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = u.username.trim().take(1).uppercase().ifBlank { "U" },
                            color = RestoRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.width(9.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = u.username,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RestoText
                    )
                    Text(
                        text = u.tanggalTeks,
                        fontSize = 10.sp,
                        color = RestoMuted
                    )
                }

                Text(
                    text = "★ " + String.format("%.1f", u.rating),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF805416)
                )
            }

            Spacer(Modifier.height(9.dp))

            Text(
                text = u.komentar,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = RestoText
            )
        }
    }
}

/** Dialog untuk menulis ulasan: pilih bintang lalu tulis komentar. */
@Composable
private fun DialogTulisUlasan(
    mengirim: Boolean,
    onTutup: () -> Unit,
    onKirim: (Double, String) -> Unit
) {
    var bintang by remember { mutableStateOf(5) }
    var komentar by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!mengirim) onTutup() },
        title = {
            Text(
                text = "Tulis Ulasan",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = RestoText
            )
        },
        text = {
            Column {
                Text(text = "Rating", fontSize = 11.sp, color = RestoMuted)

                Spacer(Modifier.height(4.dp))

                Row {
                    (1..5).forEach { i ->
                        Text(
                            text = if (i <= bintang) "★" else "☆",
                            fontSize = 26.sp,
                            color = Color(0xFFF99C10),
                            modifier = Modifier
                                .clickable { bintang = i }
                                .padding(horizontal = 2.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(text = "Ulasan", fontSize = 11.sp, color = RestoMuted)

                Spacer(Modifier.height(4.dp))

                OutlinedTextField(
                    value = komentar,
                    onValueChange = { komentar = it },
                    placeholder = {
                        Text("Bagaimana rasa dan suasananya?", fontSize = 12.sp)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    textStyle = TextStyle(fontSize = 12.sp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onKirim(bintang.toDouble(), komentar) },
                enabled = !mengirim && komentar.isNotBlank()
            ) {
                if (mengirim) {
                    CircularProgressIndicator(
                        color = RestoRed,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text("Kirim", color = RestoRed, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onTutup, enabled = !mengirim) {
                Text("Batal", color = RestoMuted)
            }
        }
    )
}
