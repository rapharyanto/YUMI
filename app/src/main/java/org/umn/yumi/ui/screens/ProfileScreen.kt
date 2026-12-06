package org.umn.yumi.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import java.io.ByteArrayOutputStream
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Close
import androidx.activity.compose.BackHandler
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.yumi.R
import org.umn.yumi.data.model.*
import org.umn.yumi.data.repository.Tersimpan
import org.umn.yumi.ui.components.TopNavBar
import org.umn.yumi.ui.theme.YumiCream
import org.umn.yumi.ui.viewmodel.ProfileViewModel
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage


private val PfMerah = Color(0xFFA51C1C)
private val PfOranyeMerah = Color(0xFFFF4500)
private val PfOranye = Color(0xFFFF8C00)
private val PfEmas = Color(0xFFFFD700)
private val PfRating = Color(0xFFF99C10)
private val PfKrim = Color(0xFFFAEBDB)
private val PfBayangan = Color(0xFFEDE6D3)
private val PfBg = Color(0xFFFFFBEA)
private val PfInk = Color(0xFF222222)
private val PfMuted = Color(0xFF777777)
private val PfCard = Color.White




@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    fotoProfil: String? = "foto_profil",
    onBukaResto: (Int) -> Unit = {},
    /** Dipanggil setelah user menekan "Keluar Akun" dan mengonfirmasi. */
    onLogout: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel(),
) {

    var tabAktif by viewModel::tabAktif
    var filterAktif by viewModel::filterAktif

    var tampilPencapaian by viewModel::tampilPencapaian
    var tampilNotif by viewModel::tampilNotif
    var tampilSetelan by viewModel::tampilSetelan
    var adaNotifBaru by viewModel::adaNotifBaru


    val context = LocalContext.current
    val bagikanProfil = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Lihat profil kulinerku di Yumi! 48 resto dikunjungi, 19 review ditulis.")
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan profil"))
    }

    // Setiap kali user menambah/menghapus bookmark dari Beranda, daftar ini
    // dimuat ulang dari database.
    val jumlahBookmark = Tersimpan.id.size
    LaunchedEffect(jumlahBookmark) { viewModel.muatTersimpan() }
    // Setiap kali halaman profil dibuka lagi (mis. setelah menulis ulasan),
    // username, daftar tersimpan, dan riwayat disegarkan dari database.
    LaunchedEffect(Unit) {
        viewModel.muatProfil()
        viewModel.muatRiwayat()
    }

    val daftarTersimpan = viewModel.daftarTersimpan
    val memuatTersimpan = viewModel.memuatTersimpan
    val ulasanSaya = viewModel.ulasanSaya
    val memuatRiwayat = viewModel.memuatRiwayat

    var tampilGantiNama by remember { mutableStateOf(false) }
    // Dialog konfirmasi keluar akun. Sengaja pakai konfirmasi: tombolnya ada
    // di paling bawah daftar, gampang kepencet tanpa sengaja saat scroll.
    var tampilKonfirmasiKeluar by remember { mutableStateOf(false) }

    // Pemilih foto dari galeri. Hasilnya diperkecil ke 256 px lalu disimpan
    // sebagai base64 di kolom avatar_base64 tabel profiles.
    val pemilihFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val base64 = uriKeBase64(context, uri)
            if (base64 != null) viewModel.gantiFoto(base64)
        }
    }
    val namaFilter = viewModel.namaFilter
    val tersimpanTampil = viewModel.tersimpanTampil
    val jumlahFilter = viewModel.jumlahFilter

    Box(modifier.fillMaxSize()) {
        Scaffold(
            containerColor = PfBg,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                // Header yang sama dengan Beranda + tombol notifikasi.
                TopBar(
                    adaNotifBaru = adaNotifBaru,
                    onNotif = {
                        tampilNotif = true
                        adaNotifBaru = false
                    },
                )
            }
        ) { padding ->

            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { HeaderRow(onShare = bagikanProfil, onSetelan = { tampilSetelan = true }) }
                item {
                    ProfilInfo(
                        username = viewModel.usernameTeks,
                        email = viewModel.emailTeks,
                        jumlahTersimpan = daftarTersimpan.size,
                        jumlahUlasan = ulasanSaya.size,
                        onGantiNama = { tampilGantiNama = true },
                        onGantiFoto = {
                            pemilihFoto.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
                item { AchievementCard(onLihatSemua = { tampilPencapaian = true }) }
                item {
                    TabUtama(
                        jumlahTersimpan = daftarTersimpan.size,
                        tabAktif = tabAktif,
                        onPilih = { tabAktif = it }
                    )
                }

                if (tabAktif == 0) {

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(namaFilter.size) { i ->
                                ChipFilter(
                                    teks = "${namaFilter[i]} (${jumlahFilter[i]})",
                                    aktif = filterAktif == i,
                                    onClick = { filterAktif = i }
                                )
                            }
                        }
                    }
                    if (memuatTersimpan && daftarTersimpan.isEmpty()) {
                        item {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PfMerah)
                            }
                        }
                    }

                    if (!memuatTersimpan && daftarTersimpan.isEmpty()) {
                        item { KartuKosongTersimpan() }
                    }

                    items(tersimpanTampil, key = { it.id }) { resto ->
                        RestoCardAsli(
                            r = resto,
                            onClick = { onBukaResto(resto.id) },
                            onHapus = { viewModel.hapusTersimpan(resto.id) }
                        )
                    }
                } else {

                    if (memuatRiwayat && ulasanSaya.isEmpty()) {
                        item {
                            Box(
                                Modifier.fillMaxWidth().padding(vertical = 30.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PfMerah)
                            }
                        }
                    }

                    if (!memuatRiwayat && ulasanSaya.isEmpty()) {
                        item { KartuKosongRiwayat() }
                    }

                    items(ulasanSaya, key = { it.id ?: it.hashCode().toLong() }) { u ->
                        KartuUlasanProfil(
                            u = u,
                            namaResto = viewModel.namaResto[u.restaurantId]
                                ?: "Resto #${u.restaurantId}"
                        )
                    }
                }

                // Tombol keluar ditaruh paling bawah, setelah seluruh isi profil.
                // Bukan di header: aksi ini destruktif, jadi lebih baik tidak
                // berdekatan dengan tombol yang sering dipakai.
                item { TombolKeluarAkun(onClick = { tampilKonfirmasiKeluar = true }) }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }


        if (tampilGantiNama) {
            DialogGantiNama(
                namaAwal = viewModel.usernameTeks,
                menyimpan = viewModel.menyimpanProfil,
                onTutup = { tampilGantiNama = false },
                onSimpan = { nama ->
                    viewModel.simpanProfil(nama, viewModel.avatarBase64)
                    tampilGantiNama = false
                }
            )
        }

        if (tampilPencapaian) SheetPencapaian(viewModel.daftarPencapaian, onTutup = { tampilPencapaian = false })
        if (tampilNotif) SheetNotifikasi(viewModel.daftarNotif, onTutup = { tampilNotif = false })
        if (tampilSetelan) SheetSetelan(viewModel, onTutup = { tampilSetelan = false })

        if (tampilKonfirmasiKeluar) {
            DialogKonfirmasiKeluar(
                onTutup = { tampilKonfirmasiKeluar = false },
                onKeluar = {
                    tampilKonfirmasiKeluar = false
                    onLogout()
                }
            )
        }
    }
}

/**
 * Foto Gedung untuk kartu "Tempat Tersimpan" di Profil.
 *
 * Model gambarnya datang dari `Restaurant.fotoGedungModel` — sumber yang sama
 * dengan kartu For You, Nearby, header Detail, dan bento Peta. Sebelumnya
 * kartu ini menebak nama drawable dari nama resto (`foto_<nama>`), yang
 * hampir selalu tidak ada, sehingga yang tampil cuma gradasi kosong.
 *
 * [warna] tetap dipertahankan sebagai alas gradasi: terlihat sesaat saat
 * gambar dimuat dan jadi latar kalau gambarnya gagal.
 */
@Composable
fun FotoGedungKartu(
    model: Any?,
    modifier: Modifier,
    warna: List<Color> = listOf(Color(0xFFE9B49A), Color(0xFFB5701A)),
    konten: @Composable BoxScope.() -> Unit = {}
) {
    Box(modifier) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(warna)))
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.logo_yumi_transparant),
            error = painterResource(id = R.drawable.logo_yumi_transparant),
            modifier = Modifier.fillMaxSize()
        )
        konten()
    }
}


/**
 * Header halaman Profil: memakai [TopNavBar] yang sama dengan Beranda,
 * Jelajah, dan Peta (logo YUMI + kecamatan user + foto profil), dengan
 * tambahan tombol notifikasi di sisi kanan.
 */
@Composable
fun TopBar(adaNotifBaru: Boolean, onNotif: () -> Unit) {
    TopNavBar(
        onProfilClick = {},
        aksiKanan = {
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onNotif)
                    .padding(6.dp)
            ) {
                Icon(
                    Icons.Outlined.Notifications,
                    "Notifikasi",
                    tint = YumiCream,
                    modifier = Modifier.size(22.dp)
                )
                if (adaNotifBaru) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(PfOranyeMerah)
                            .align(Alignment.TopEnd)
                    )
                }
            }
        },
    )
}

@Composable
fun HeaderRow(onShare: () -> Unit, onSetelan: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Profil Kuliner", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PfInk)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onShare) { Icon(Icons.Outlined.Share, "Bagikan", tint = PfInk, modifier = Modifier.size(20.dp)) }
        IconButton(onClick = onSetelan) { Icon(Icons.Outlined.Settings, "Pengaturan", tint = PfInk, modifier = Modifier.size(20.dp)) }
    }
}


@Composable
fun ProfilInfo(
    username: String,
    email: String?,
    jumlahTersimpan: Int,
    jumlahUlasan: Int,
    onGantiNama: () -> Unit,
    onGantiFoto: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(170.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                AvatarPengguna(ukuran = 150.dp, onClick = onGantiFoto)

                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(PfMerah)
                        .clickable { onGantiFoto() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Edit, "Ganti foto",
                        tint = Color.White, modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                username,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = PfInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Filled.Edit, "Ganti username",
                tint = PfMerah,
                modifier = Modifier.size(16.dp).clickable { onGantiNama() }
            )
        }

        if (!email.isNullOrBlank()) {
            Text(email, fontSize = 11.sp, color = PfMuted)
        }

        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Statistik("$jumlahTersimpan", "Disimpan", PfInk)
            Statistik("$jumlahUlasan", "Review", PfOranyeMerah)
        }
    }
}

@Composable
fun Statistik(angka: String, label: String, warna: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(angka, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = warna)
        Text(label, fontSize = 11.sp, color = PfMuted)
    }
}


@Composable
fun AchievementCard(onLihatSemua: () -> Unit) {
    KartuPutih {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.EmojiEvents, null, tint = PfRating, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pencapaian Foodie", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PfInk)
                Spacer(Modifier.weight(1f))
                Text(
                    "Lihat Semua (9)", fontSize = 11.sp, color = PfMerah, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onLihatSemua).padding(6.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Lencana(Icons.Filled.LocalFireDepartment, PfKrim, PfOranyeMerah, "Master Sambal", "Tier Emas")
                Lencana(Icons.Filled.Coffee, PfKrim, PfOranye, "Coffee Hunter", "24 Kafe")
                Lencana(Icons.Filled.Verified, PfKrim, PfMerah, "Reviewer Jujur", "Top 5%")
            }
        }
    }
}

@Composable
fun Lencana(icon: ImageVector, bg: Color, tint: Color, judul: String, sub: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(judul, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PfInk)
        Text(sub, fontSize = 10.sp, color = PfMuted)
    }
}


@Composable
fun TabUtama(jumlahTersimpan: Int, tabAktif: Int, onPilih: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TombolTab("Tersimpan ($jumlahTersimpan)", Icons.Filled.Bookmark, tabAktif == 0) { onPilih(0) }
        Spacer(Modifier.width(8.dp))
        TombolTab("Riwayat Kunjungan", Icons.Outlined.History, tabAktif == 1) { onPilih(1) }
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.FilterList, null, tint = PfMuted, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun TombolTab(teks: String, icon: ImageVector, aktif: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (aktif) PfMerah else Color.Transparent)
            .border(BorderStroke(1.dp, if (aktif) PfMerah else PfBayangan), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (aktif) Color.White else PfInk, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(teks, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (aktif) Color.White else PfInk)
    }
}

@Composable
fun ChipFilter(teks: String, aktif: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (aktif) PfKrim else Color.Transparent)
            .border(BorderStroke(1.dp, if (aktif) PfMerah else PfBayangan), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(teks, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (aktif) PfMerah else PfInk)
    }
}


/**
 * Kartu resto tersimpan. Datanya langsung dari tabel `restaurants`, bukan
 * daftar contoh — jadi nama, alamat, kategori, harga, dan rating selalu asli.
 */
@Composable
fun RestoCardAsli(
    r: Restaurant,
    onClick: () -> Unit = {},
    onHapus: () -> Unit = {}
) {
    KartuPutih {
        Row(
            Modifier
                .padding(12.dp)
                .clickable { onClick() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            FotoGedungKartu(
                model = r.fotoGedungModel,
                modifier = Modifier.size(width = 84.dp, height = 96.dp).clip(RoundedCornerShape(12.dp)),
                warna = listOf(Color(0xFFD9A066), Color(0xFF7A4A21))
            ) {
                Row(
                    Modifier.padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Star, null, tint = PfRating, modifier = Modifier.size(12.dp))
                    Text(r.ratingText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PfInk)
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        r.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PfInk,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        Icons.Filled.Bookmark, "Hapus dari tersimpan", tint = PfMerah,
                        modifier = Modifier.size(20.dp).clickable { onHapus() }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Place, null, tint = PfMuted, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        r.address ?: r.location, fontSize = 11.sp, color = PfMuted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    r.category, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = PfMerah,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(PfKrim)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        r.priceText, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f), color = PfMuted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        Modifier.clip(RoundedCornerShape(20.dp)).background(PfKrim)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Star, null, tint = PfRating, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(r.ratingText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PfInk)
                    }
                }
            }
        }
    }
}

/** Ditampilkan saat user belum menyimpan resto apa pun. */
@Composable
fun KartuKosongTersimpan() {
    KartuPutih {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Outlined.BookmarkAdd, null, tint = PfMuted, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                "Belum ada resto tersimpan", fontSize = 14.sp,
                fontWeight = FontWeight.Bold, color = PfInk
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Tekan ikon bookmark di kartu resto pada Beranda untuk menyimpannya di sini.",
                fontSize = 11.sp, color = PfMuted, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun KartuPutih(konten: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PfCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        content = konten
    )
}




@Composable
fun DialogKartu(judul: String, onTutup: () -> Unit, konten: @Composable ColumnScope.() -> Unit) {
    BackHandler(onBack = onTutup)   // tombol Back menutup pop-up
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTutup),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = PfCard)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(judul, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PfInk, modifier = Modifier.weight(1f))
                    IconButton(onClick = onTutup) { Icon(Icons.Filled.Close, "Tutup", tint = PfInk) }
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = konten
                )
            }
        }
    }
}

@Composable
fun SheetPencapaian(daftar: List<Pencapaian>, onTutup: () -> Unit) {
    DialogKartu("Semua Pencapaian (9)", onTutup) {
        Text("6 terbuka • 3 masih terkunci", fontSize = 12.sp, color = PfMuted)
        daftar.forEach { p ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PfBg).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(p.bg), contentAlignment = Alignment.Center) {
                    Icon(p.icon, null, tint = p.tint, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.judul, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (p.terbuka) PfInk else PfMuted)
                    Text(p.sub, fontSize = 11.sp, color = PfMuted)
                }
                if (!p.terbuka) Icon(Icons.Filled.Lock, null, tint = PfMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}



@Composable
fun SheetNotifikasi(daftar: List<Notif>, onTutup: () -> Unit) {
    DialogKartu("Notifikasi", onTutup) {
        daftar.forEach { n ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PfBg).padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(PfKrim), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Notifications, null, tint = PfMerah, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(n.judul, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PfInk)
                    Text(n.isi, fontSize = 12.sp, color = PfMuted, lineHeight = 17.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(n.waktu, fontSize = 10.sp, color = PfMerah)
                }
            }
        }
    }
}

@Composable
fun SheetSetelan(viewModel: ProfileViewModel, onTutup: () -> Unit) {
    var notifAktif by viewModel::notifAktif
    var lokasiOtomatis by viewModel::lokasiOtomatis
    var profilPublik by viewModel::profilPublik

    DialogKartu("Pengaturan", onTutup) {
        BarisSwitch("Notifikasi", "Terima kabar review dan promo", notifAktif) { notifAktif = it }
        BarisSwitch("Lokasi otomatis", "Deteksi lokasimu untuk rekomendasi", lokasiOtomatis) { lokasiOtomatis = it }
        BarisSwitch("Profil publik", "Orang lain bisa melihat profil kulinermu", profilPublik) { profilPublik = it }
    }
}

@Composable
fun BarisSwitch(judul: String, deskripsi: String, aktif: Boolean, onUbah: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(judul, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PfInk)
            Text(deskripsi, fontSize = 11.sp, color = PfMuted)
        }
        Switch(
            checked = aktif,
            onCheckedChange = onUbah,
            colors = SwitchDefaults.colors(checkedTrackColor = PfMerah, checkedThumbColor = Color.White)
        )
    }
}

/** Satu baris riwayat kunjungan = satu ulasan yang pernah user tulis. */
@Composable
fun KartuUlasanProfil(u: Ulasan, namaResto: String) {
    KartuPutih {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PfKrim),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.History, null, tint = PfMerah, modifier = Modifier.size(22.dp))
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    namaResto,
                    fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PfInk,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(u.tanggalTeks, fontSize = 11.sp, color = PfMuted)

                Spacer(Modifier.height(6.dp))

                Row {
                    repeat(5) { i ->
                        Icon(
                            Icons.Filled.Star, null,
                            tint = if (i < u.rating.toInt()) PfRating else PfBayangan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(u.komentar, fontSize = 12.sp, color = PfInk, lineHeight = 17.sp)
            }
        }
    }
}

/** Akun baru belum punya ulasan, jadi riwayat memang kosong. */
@Composable
fun KartuKosongRiwayat() {
    KartuPutih {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Outlined.History, null, tint = PfMuted, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                "Belum ada riwayat", fontSize = 14.sp,
                fontWeight = FontWeight.Bold, color = PfInk
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Riwayat kunjungan terisi otomatis setiap kali kamu menulis ulasan di halaman detail resto.",
                fontSize = 11.sp, color = PfMuted, textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Tombol "Keluar Akun" di dasar halaman Profil.
 *
 * Gayanya sengaja beda dari kartu lain: latar putih + garis tepi merah tipis +
 * teks merah, supaya terbaca sebagai aksi keluar dan bukan menu biasa. Bukan
 * tombol merah penuh, karena keluar akun tidak boleh terlihat seperti ajakan.
 */
@Composable
fun TombolKeluarAkun(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PfCard)
            .border(
                BorderStroke(1.dp, PfMerah.copy(alpha = 0.35f)),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Logout,
            null,
            tint = PfMerah,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "Keluar Akun",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = PfMerah
        )
    }
}

/** Konfirmasi sebelum benar-benar keluar — mencegah tap tak sengaja. */
@Composable
fun DialogKonfirmasiKeluar(onTutup: () -> Unit, onKeluar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onTutup,
        title = {
            Text(
                "Keluar dari akun?",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = PfInk
            )
        },
        text = {
            Text(
                "Kamu akan kembali ke halaman awal dan harus masuk lagi untuk " +
                    "melihat resto tersimpan serta riwayat kunjunganmu. " +
                    "Datamu tidak dihapus.",
                fontSize = 12.sp,
                color = PfMuted,
                lineHeight = 18.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onKeluar) {
                Text("Keluar", color = PfMerah, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onTutup) {
                Text("Batal", color = PfMuted)
            }
        }
    )
}

/** Dialog ganti username. */
@Composable
fun DialogGantiNama(
    namaAwal: String,
    menyimpan: Boolean,
    onTutup: () -> Unit,
    onSimpan: (String) -> Unit
) {
    var teks by remember { mutableStateOf(namaAwal) }

    AlertDialog(
        onDismissRequest = { if (!menyimpan) onTutup() },
        title = { Text("Ganti Username", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PfInk) },
        text = {
            OutlinedTextField(
                value = teks,
                onValueChange = { teks = it },
                singleLine = true,
                label = { Text("Username", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(teks) },
                enabled = !menyimpan && teks.isNotBlank()
            ) {
                if (menyimpan) {
                    CircularProgressIndicator(color = PfMerah, modifier = Modifier.size(16.dp))
                } else {
                    Text("Simpan", color = PfMerah, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onTutup, enabled = !menyimpan) {
                Text("Batal", color = PfMuted)
            }
        }
    )
}

/**
 * Foto galeri -> base64. Diperkecil dulu ke maksimal 256 px dan dikompres
 * JPEG 80% supaya kolom avatar_base64 tidak membengkak.
 */
fun uriKeBase64(context: Context, uri: Uri): String? = try {
    val input = context.contentResolver.openInputStream(uri)
    val bitmap = input?.use { BitmapFactory.decodeStream(it) }
    if (bitmap == null) {
        null
    } else {
        val sisiTerpanjang = maxOf(bitmap.width, bitmap.height).coerceAtLeast(1)
        val skala = if (sisiTerpanjang > 256) 256f / sisiTerpanjang else 1f
        val kecil = if (skala < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * skala).toInt().coerceAtLeast(1),
                (bitmap.height * skala).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val keluaran = ByteArrayOutputStream()
        kecil.compress(Bitmap.CompressFormat.JPEG, 80, keluaran)
        Base64.encodeToString(keluaran.toByteArray(), Base64.NO_WRAP)
    }
} catch (e: Exception) {
    null
}
