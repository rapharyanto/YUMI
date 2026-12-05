package org.umn.yumi.data.repository

/**
 * Membersihkan sisa format Markdown dari jawaban Gemini.
 *
 * Kenapa perlu: Gemini kadang membalas dengan penekanan ala Markdown, misalnya
 * "Coba **Kopi Kenangan**, kopinya enak". Di halaman Voice AI teks itu tidak
 * dirender sebagai Markdown, jadi tanda bintangnya ikut tampil dan ikut
 * dibacakan TTS ("bintang bintang Kopi Kenangan bintang bintang").
 *
 * Pembersihan dilakukan di sisi teks, bukan di UI, supaya satu sumber
 * kebenaran: gelembung chat, TTS, dan riwayat percakapan semuanya bersih.
 * Prompt di [GeminiRepository] juga sudah melarang Markdown; fungsi ini adalah
 * jaring pengaman kalau model tetap memakainya.
 */
object FormatTeksAi {

    /** **tebal** */
    private val TEBAL_BINTANG = Regex("""\*\*([^*]+?)\*\*""")

    /** __tebal__ */
    private val TEBAL_GARIS = Regex("""__([^_]+?)__""")

    /** *miring* — hanya kalau bintangnya mengapit kata, bukan tanda kali. */
    private val MIRING_BINTANG = Regex("""(?<![\w*])\*([^*\n]+?)\*(?![\w*])""")

    /** _miring_ — hanya kalau garis bawahnya mengapit kata, bukan snake_case. */
    private val MIRING_GARIS = Regex("""(?<![\w_])_([^_\n]+?)_(?![\w_])""")

    /** `kode` */
    private val KODE = Regex("""`([^`\n]+)`""")

    /** Judul Markdown di awal baris: "# Judul", "### Sub" */
    private val JUDUL = Regex("""(?m)^[ \t]{0,3}#{1,6}[ \t]*""")

    /** Butir daftar berbintang di awal baris: "* item" atau "• item" */
    private val BUTIR = Regex("""(?m)^[ \t]*[*•][ \t]+""")

    /** Spasi/tab beruntun yang tersisa setelah tanda dihapus. */
    private val SPASI_GANDA = Regex("""[ \t]{2,}""")

    /** Lebih dari satu baris kosong beruntun. */
    private val BARIS_KOSONG = Regex("""\n{3,}""")

    /**
     * Buang seluruh penanda Markdown dan rapikan spasinya.
     *
     * Contoh:
     * ```
     * "Coba **Kopi Kenangan** (*kopi*) atau __McDonald's__."
     *   -> "Coba Kopi Kenangan (kopi) atau McDonald's."
     * ```
     */
    fun bersihkanMarkdown(teks: String): String {
        if (teks.isBlank()) return ""

        var hasil = teks
        hasil = TEBAL_BINTANG.replace(hasil, "$1")
        hasil = TEBAL_GARIS.replace(hasil, "$1")
        hasil = MIRING_BINTANG.replace(hasil, "$1")
        hasil = MIRING_GARIS.replace(hasil, "$1")
        hasil = KODE.replace(hasil, "$1")
        hasil = JUDUL.replace(hasil, "")
        hasil = BUTIR.replace(hasil, "")

        // Sisa tanda yang tidak berpasangan (mis. "**" ganjil atau "*" tunggal).
        hasil = hasil.replace("*", "")
        hasil = hasil.replace("`", "")

        hasil = SPASI_GANDA.replace(hasil, " ")
        hasil = BARIS_KOSONG.replace(hasil, "\n\n")

        return hasil.lines()
            .joinToString("\n") { it.trim() }
            .trim()
    }
}
