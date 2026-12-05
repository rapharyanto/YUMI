package org.umn.yumi.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class Pencapaian(
    val judul: String, val sub: String, val icon: ImageVector,
    val bg: Color, val tint: Color, val terbuka: Boolean
)

data class Notif(val judul: String, val isi: String, val waktu: String)
