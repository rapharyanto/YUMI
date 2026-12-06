package org.umn.yumi.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.yumi.R
import org.umn.yumi.data.repository.PencariWilayah
import org.umn.yumi.ui.screens.AvatarPengguna
import org.umn.yumi.ui.screens.rememberPosisiUser
import org.umn.yumi.ui.theme.YumiCream
import org.umn.yumi.ui.theme.YumiRed
import org.umn.yumi.ui.theme.YumiTextDark

/** Bentuk wave pada header merah (lengkung di bawah). */
val HeaderWaveShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - 25f)
    cubicTo(
        size.width * 0.75f, size.height + 10f,
        size.width * 0.25f, size.height + 10f,
        0f, size.height - 25f
    )
    close()
}

/**
 * Header atas yang sama untuk Beranda, Jelajah, Peta, dan Profil:
 * logo YUMI, chip kecamatan user sekarang, dan foto profil.
 *
 * Chip lokasi TIDAK lagi ditulis "Gading Serpong" mati. Nilainya diambil dari
 * posisi GPS user lewat [PencariWilayah] (reverse geocoding OSM). Selama
 * koordinat belum terbaca, chip menampilkan teks netral, bukan nama daerah
 * yang salah.
 *
 * @param lokasi paksa teks tertentu (mis. untuk preview/desain). Null = ikuti GPS.
 * @param aksiKanan slot tambahan sebelum avatar (dipakai tombol notifikasi di Profil).
 */
@Composable
fun TopNavBar(
    modifier: Modifier = Modifier,
    lokasi: String? = null,
    onProfilClick: () -> Unit = {},
    aksiKanan: (@Composable () -> Unit)? = null,
) {
    val teksLokasi = lokasi ?: ingatKecamatanUser()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(95.dp)
            .clip(HeaderWaveShape)
            .background(color = YumiRed)
            .padding(start = 16.dp, end = 16.dp, top = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_yumi_transparant),
                    contentDescription = "LOGO YUMI",
                    modifier = Modifier.size(70.dp)
                )

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = YumiCream,
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_location),
                            contentDescription = "Location Icon",
                            colorFilter = ColorFilter.tint(YumiRed),
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = teksLokasi,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = YumiTextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            // Nama kecamatan bisa panjang ("Ciledug", "Kelapa Dua");
                            // dibatasi supaya avatar tidak terdorong keluar layar.
                            modifier = Modifier.widthIn(max = 132.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                aksiKanan?.invoke()
                AvatarPengguna(ukuran = 36.dp, onClick = onProfilClick)
            }
        }
    }
}

/**
 * Kecamatan posisi user sekarang, siap pakai sebagai teks header.
 *
 * Alurnya: minta izin + satu fix GPS ([rememberPosisiUser]) -> reverse
 * geocoding lewat [PencariWilayah] -> nama kecamatan. Kalau izin ditolak,
 * dipakai titik acuan kampus (UMN) supaya header tetap masuk akal.
 */
@Composable
fun ingatKecamatanUser(): String {
    val posisi = rememberPosisiUser()
    var nama by remember { mutableStateOf(PencariWilayah.kecamatan) }

    LaunchedEffect(posisi.lat, posisi.lng) {
        PencariWilayah.cari(posisi.lat, posisi.lng)?.let { nama = it }
    }

    return nama ?: if (posisi.dariGps) "Lokasi kamu" else "Mendeteksi lokasi…"
}
