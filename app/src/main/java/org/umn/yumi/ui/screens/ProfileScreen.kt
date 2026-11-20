package org.umn.yumi.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Bookmark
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
import androidx.compose.material3.Card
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.yumi.data.model.*
import org.umn.yumi.ui.viewmodel.ProfileViewModel
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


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

    val daftarTersimpan = viewModel.daftarTersimpan
    val daftarRiwayat = viewModel.daftarRiwayat
    val namaFilter = viewModel.namaFilter
    val tersimpanTampil = viewModel.tersimpanTampil
    val jumlahFilter = viewModel.jumlahFilter

    Box(modifier.fillMaxSize()) {
        Scaffold(
            containerColor = PfBg,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                TopBar(fotoProfil, adaNotifBaru) {
                    tampilNotif = true
                    adaNotifBaru = false
                }
            }
        ) { padding ->

            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { HeaderRow(onShare = bagikanProfil, onSetelan = { tampilSetelan = true }) }
                item { ProfilInfo(fotoProfil) }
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
                    items(tersimpanTampil, key = { it.nama }) { RestoCard(it) }
                } else {

                    items(daftarRiwayat, key = { it.nama + it.tanggal }) { RiwayatCard(it) }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }


        if (tampilPencapaian) SheetPencapaian(viewModel.daftarPencapaian, onTutup = { tampilPencapaian = false })
        if (tampilNotif) SheetNotifikasi(viewModel.daftarNotif, onTutup = { tampilNotif = false })
        if (tampilSetelan) SheetSetelan(viewModel, onTutup = { tampilSetelan = false })
    }
}

fun namaFoto(nama: String): String =
    "foto_" + nama.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

@Composable
fun FotoAtauGradasi(
    foto: String?,
    modifier: Modifier,
    warna: List<Color> = listOf(Color(0xFFE9B49A), Color(0xFFB5701A)),
    konten: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val idFoto = remember(foto) {
        if (foto == null) 0 else context.resources.getIdentifier(foto, "drawable", context.packageName)
    }
    Box(modifier) {
        if (idFoto != 0) {
            Image(painterResource(idFoto), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(warna)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Person, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(36.dp))
            }
        }
        konten()
    }
}


@Composable
fun TopBar(fotoProfil: String?, adaNotifBaru: Boolean, onNotif: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(PfBg).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.LocationOn, null, tint = PfMerah, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Jakarta Selatan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PfInk)
        Icon(Icons.Filled.KeyboardArrowDown, null, tint = PfInk, modifier = Modifier.size(16.dp))
        Spacer(Modifier.weight(1f))
        Box(Modifier.clip(CircleShape).clickable(onClick = onNotif).padding(6.dp)) {
            Icon(Icons.Outlined.Notifications, "Notifikasi", tint = PfInk, modifier = Modifier.size(22.dp))
            if (adaNotifBaru) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(PfOranyeMerah).align(Alignment.TopEnd))
            }
        }
        Spacer(Modifier.width(12.dp))
        FotoAtauGradasi(fotoProfil, Modifier.size(30.dp).clip(CircleShape))
    }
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
fun ProfilInfo(fotoProfil: String?) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(170.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
            FotoAtauGradasi(fotoProfil, Modifier.size(150.dp).clip(CircleShape))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Pencinta sambal terasi & manual brew coffee ☕ | 48 resto dikunjungi | 19 review ditulis",
            fontSize = 12.sp, color = PfMuted, textAlign = TextAlign.Center, lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Statistik("48", "Dikunjungi", PfInk)
            Statistik("26", "Disimpan", PfInk)
            Statistik("19", "Review", PfInk)
            Statistik("3.4k", "Pembaca", PfOranyeMerah)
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


@Composable
fun RestoCard(r: Resto) {
    KartuPutih {
        Row(Modifier.padding(12.dp)) {
            FotoAtauGradasi(
                r.foto ?: namaFoto(r.nama),
                Modifier.size(width = 84.dp, height = 96.dp).clip(RoundedCornerShape(12.dp)),
                warna = listOf(Color(0xFFD9A066), Color(0xFF7A4A21))
            ) {
                Row(
                    Modifier.padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Star, null, tint = PfRating, modifier = Modifier.size(12.dp))
                    Text(r.rating, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PfInk)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        r.nama, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PfInk,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Icon(Icons.Filled.Bookmark, null, tint = PfMerah, modifier = Modifier.size(20.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Place, null, tint = PfMuted, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(r.lokasi, fontSize = 11.sp, color = PfMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    r.tag, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = PfMerah,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(PfKrim)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        r.info, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f),
                        color = if (r.info.startsWith("Buka sekarang")) PfOranyeMerah else PfMuted
                    )
                    Row(
                        Modifier.clip(RoundedCornerShape(20.dp)).background(PfKrim)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(r.aksiIcon, null, tint = PfMerah, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(r.aksi, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PfMerah)
                    }
                }
            }
        }
    }
}


@Composable
fun RiwayatCard(k: Kunjungan) {
    KartuPutih {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PfKrim),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.History, null, tint = PfMerah, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(k.nama, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PfInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(k.tanggal, fontSize = 11.sp, color = PfMuted)
                Spacer(Modifier.height(6.dp))
                Row {
                    repeat(5) { i ->
                        Icon(
                            Icons.Filled.Star, null,
                            tint = if (i < k.bintang) PfRating else PfBayangan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(k.catatan, fontSize = 12.sp, color = PfInk, lineHeight = 17.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (k.sudahReview) "Review ditulis" else "Belum direview",
                    fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    color = if (k.sudahReview) PfOranyeMerah else PfMerah,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(if (k.sudahReview) PfKrim else PfKrim)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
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