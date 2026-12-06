package org.umn.yumi.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.umn.yumi.data.model.TagResto
import org.umn.yumi.ui.theme.SoftBlue
import org.umn.yumi.ui.theme.YumiBlue
import org.umn.yumi.ui.theme.YumiGreen
import org.umn.yumi.ui.theme.YumiGreenBG
import org.umn.yumi.ui.theme.YumiOrangeBG
import org.umn.yumi.ui.theme.YumiOrangeSecondary

/**
 * Chip tag di kartu resto (For You & Nearby).
 *
 * Satu komponen dipakai dua layar supaya chip untuk tag yang sama tidak
 * pernah beda warna antar halaman. Warna dikelompokkan per MAKNA, bukan per
 * tag satu-satu:
 *
 *   hijau  -> status halal
 *   merah  -> non-halal (sengaja beda keluarga warna, bukan cuma beda teks)
 *   biru   -> info praktis: jam buka & suasana
 *   oranye -> jenis makanan / tipe tempat
 */
data class WarnaTag(val latar: Color, val teks: Color)

private val NonHalalLatar = Color(0xFFF7DCD5)
private val NonHalalTeks = Color(0xFFA32622)

/** Warna chip untuk [tag]. Tag tak dikenal tetap dapat warna oranye (default). */
fun warnaTag(tag: String): WarnaTag = when (tag) {
    TagResto.HALAL -> WarnaTag(YumiGreenBG, YumiGreen)
    TagResto.NON_HALAL -> WarnaTag(NonHalalLatar, NonHalalTeks)
    in TagResto.JAM, in TagResto.SUASANA -> WarnaTag(SoftBlue, YumiBlue)
    else -> WarnaTag(YumiOrangeBG, YumiOrangeSecondary)
}

@Composable
fun ChipTag(
    tag: String,
    modifier: Modifier = Modifier,
    /** Versi kecil untuk kartu ringkas (daftar Jelajah), bukan kartu besar Beranda. */
    ringkas: Boolean = false,
) {
    val warna = warnaTag(tag)
    Surface(
        color = warna.latar,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier,
    ) {
        Text(
            text = tag,
            fontSize = if (ringkas) 9.sp else 12.sp,
            color = warna.teks,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = if (ringkas) 7.dp else 10.dp,
                vertical = if (ringkas) 2.dp else 4.dp,
            ),
        )
    }
}
