package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.umn.yumi.data.repository.FormatTeksAi

/**
 * Memastikan jawaban Gemini tampil & dibacakan tanpa penanda Markdown.
 * Kasus nyata: Gemini menulis nama resto dengan **dua bintang** di halaman
 * Voice AI, lalu tanda itu ikut terbaca oleh TTS.
 */
class FormatTeksAiTest {

    @Test
    fun `bintang ganda pada nama resto dihapus`() {
        assertEquals(
            "Coba Kopi Kenangan, kopinya enak.",
            FormatTeksAi.bersihkanMarkdown("Coba **Kopi Kenangan**, kopinya enak."),
        )
    }

    @Test
    fun `miring dengan bintang dihapus`() {
        assertEquals(
            "McDonald's dekat sini.",
            FormatTeksAi.bersihkanMarkdown("*McDonald's* dekat sini."),
        )
    }

    @Test
    fun `garis bawah ganda dihapus`() {
        assertEquals(
            "Five Monkeys Burger favorit.",
            FormatTeksAi.bersihkanMarkdown("__Five Monkeys Burger__ favorit."),
        )
    }

    @Test
    fun `judul dan butir markdown dirapikan`() {
        val masukan = """
            ### Rekomendasi
            * **Kwetiau 28 AHo** — kwetiau sapi
            * *Podjok Selera Nusantara* — murah
        """.trimIndent()

        assertEquals(
            "Rekomendasi\nKwetiau 28 AHo — kwetiau sapi\nPodjok Selera Nusantara — murah",
            FormatTeksAi.bersihkanMarkdown(masukan),
        )
    }

    @Test
    fun `tidak ada bintang yang tersisa`() {
        val hasil = FormatTeksAi.bersihkanMarkdown("**A** dan *B* dan ***C***")
        assertFalse(hasil.contains("*"))
        assertEquals("A dan B dan C", hasil)
    }

    @Test
    fun `snake case tidak dirusak`() {
        // Garis bawah yang mengapit kata utuh saja yang dianggap miring,
        // jadi nama kolom seperti price_min tetap utuh.
        assertEquals(
            "kolom price_min dipakai",
            FormatTeksAi.bersihkanMarkdown("kolom `price_min` dipakai"),
        )
    }

    @Test
    fun `backtick dihapus`() {
        assertEquals(
            "pakai price_min",
            FormatTeksAi.bersihkanMarkdown("pakai `price_min`"),
        )
    }

    @Test
    fun `teks kosong aman`() {
        assertEquals("", FormatTeksAi.bersihkanMarkdown(""))
        assertEquals("", FormatTeksAi.bersihkanMarkdown("   \n  "))
    }

    @Test
    fun `spasi berlebih dirapikan`() {
        assertEquals(
            "Kopi Kenangan dekat.",
            FormatTeksAi.bersihkanMarkdown("Kopi   **Kenangan**   dekat."),
        )
    }
}
