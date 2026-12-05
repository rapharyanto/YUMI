package org.umn.yumi.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Warna bookmark versi terisi: #59413C.
 * Nilainya sama dengan `YumiTextDark` di ui/theme/Color.kt, tapi ditulis
 * eksplisit di sini supaya ikon tetap sesuai spesifikasi desain walau
 * palet tema diubah nanti.
 */
val WarnaBookmarkTerisi = Color(0xFF59413C)

/**
 * Ikon bookmark versi TERISI (solid).
 *
 * Dipakai di halaman Beranda — kartu resto pada tab For You dan Nearby —
 * saat user sudah menekan ikon bookmark / resto sudah tersimpan.
 *
 * Ukuran mengikuti spesifikasi desain: 12 dp x 14.29 dp, warna solid #59413C.
 * Versi belum tersimpan tetap memakai `R.drawable.ic_bookmark` (outline).
 */
val BookmarkTerisi: ImageVector by lazy {
    ImageVector.Builder(
        name = "BookmarkTerisi",
        defaultWidth = 12.dp,
        defaultHeight = 14.29.dp,
        viewportWidth = 12f,
        viewportHeight = 14.29f,
    ).apply {
        addPath(
            pathData = PathParser().parsePathString(PATH_BOOKMARK).toNodes(),
            fill = SolidColor(WarnaBookmarkTerisi),
        )
    }.build()
}

/**
 * Bentuk bookmark: dua sudut atas membulat (radius 2), sisi kiri-kanan lurus,
 * dan ujung bawah membentuk lekuk "V" (notch) khas ikon simpan.
 * Titik lekuk di y = 10.87 — rasio 0.76 dari tinggi total, sama seperti
 * ikon bookmark Material.
 */
private const val PATH_BOOKMARK =
    "M2 0 H10 A2 2 0 0 1 12 2 V14.29 L6 10.87 L0 14.29 V2 A2 2 0 0 1 2 0 Z"
