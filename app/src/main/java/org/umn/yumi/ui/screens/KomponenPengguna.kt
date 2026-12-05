package org.umn.yumi.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.yumi.data.repository.SesiUser
import org.umn.yumi.ui.theme.YumiRed

/**
 * Foto profil user. Dipakai di Beranda, Jelajah, dan halaman Profil supaya
 * tampilannya sama di semua tempat.
 *
 * Kalau user belum memasang foto, ditampilkan huruf pertama username di
 * lingkaran merah muda.
 */
@Composable
fun AvatarPengguna(
    ukuran: Dp = 36.dp,
    onClick: (() -> Unit)? = null,
    garisTepi: Color? = null,
) {
    val base64 = SesiUser.avatarBase64
    val bitmap = remember(base64) { base64?.let { base64KeImageBitmap(it) } }
    val inisial = SesiUser.username.trim().take(1).uppercase().ifBlank { "Y" }

    Box(
        modifier = Modifier
            .size(ukuran)
            .then(
                if (garisTepi != null) Modifier.border(2.dp, garisTepi, CircleShape)
                else Modifier
            )
            .clip(CircleShape)
            .background(YumiRed.copy(alpha = 0.14f))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Foto profil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = inisial,
                color = YumiRed,
                fontSize = (ukuran.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** "data:image/jpeg;base64,...." atau base64 mentah -> bitmap. */
fun base64KeImageBitmap(teks: String): ImageBitmap? = try {
    val bersih = teks.substringAfter("base64,", teks)
    val bytes = Base64.decode(bersih, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
} catch (e: Exception) {
    null
}
