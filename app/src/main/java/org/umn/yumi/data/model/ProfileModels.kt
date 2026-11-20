package org.umn.yumi.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class Kategori { KOPI_WFH, MAKAN_MALAM }

data class Resto(
    val nama: String,
    val lokasi: String,
    val kategori: Kategori,
    val tag: String,
    val rating: String,
    val info: String,
    val aksi: String,
    val aksiIcon: ImageVector,
    val foto: String? = null
)

data class Kunjungan(
    val nama: String,
    val tanggal: String,
    val catatan: String,
    val bintang: Int,
    val sudahReview: Boolean
)

data class Pencapaian(
    val judul: String, val sub: String, val icon: ImageVector,
    val bg: Color, val tint: Color, val terbuka: Boolean
)

data class Notif(val judul: String, val isi: String, val waktu: String)
