package org.umn.yumi.data.model

import org.umn.yumi.R
import org.umn.yumi.ui.screens.homepage.LocalRestoImages

/**
 * Satu baris di daftar "Menu Populer" halaman Detail Resto.
 *
 * [foto] bertipe `Any` karena bisa berupa URL dari Supabase Storage atau
 * drawable lokal — sama seperti foto resto lainnya, supaya Coil bisa menerima
 * keduanya lewat satu pemanggilan `AsyncImage`.
 */
data class ItemMenuPopuler(
    val nomor: Int,
    val nama: String,
    val harga: String,
    val foto: Any,
)

/**
 * SUMBER TUNGGAL foto restoran.
 *
 * Ada dua jenis foto di aplikasi ini:
 *
 * 1. **Foto Gedung** — satu foto bangunan/tempat resto. Foto yang SAMA dipakai
 *    di lima tempat: kartu For You, kartu Nearby, header Detail Resto, tile
 *    besar di bento foto halaman Peta, dan kartu Tempat Tersimpan di Profil.
 *    Sebelumnya tiap layar punya rantai cadangan sendiri-sendiri, jadi resto
 *    yang sama bisa tampil beda foto (atau bahkan cuma gradasi kosong di
 *    Profil). Sekarang semuanya lewat [gedung].
 *
 * 2. **Foto Menu Populer** — 5 foto menu di tab "Menu Populer" halaman Detail.
 *    Dua foto pertamanya juga dipakai sebagai dua tile kecil di halaman Peta,
 *    jadi urutan array di database itu penting.
 *
 * Urutan sumber data (yang pertama menang):
 *   kolom `foto_gedung` / `menu_foto` di tabel `restaurants`
 *     -> `image_url` (kolom lama, dipertahankan supaya data lama tetap jalan)
 *     -> drawable lokal di APK (fallback offline / sebelum foto diupload)
 *
 * Semua nilai balik berupa `Any` karena Compose + Coil menerima dua-duanya:
 * `String` (URL http/https) atau `Int` (resource id drawable).
 */
object FotoResto {

    /** Jumlah foto menu yang ditampilkan di tab "Menu Populer". */
    const val JUMLAH_MENU = 5

    /** Jumlah foto menu yang ikut tampil di halaman Peta (dua tile kecil). */
    const val JUMLAH_MENU_PETA = 2

    /**
     * Drawable makanan yang dipakai kalau database belum punya `menu_foto`.
     *
     * Dipilih bergiliran (rotasi) berdasarkan id + nama resto, jadi tiap resto
     * mendapat 5 foto yang berbeda dan urutannya selalu sama setiap kali layar
     * dibuka — bukan acak yang berubah-ubah tiap recomposition.
     */
    private val KOLAM_MENU = listOf(
        R.drawable.bakso_food,
        R.drawable.bu_yudhi,
        R.drawable.five_monkeys,
        R.drawable.foto_bakso_solo_samrat,
        R.drawable.kopi_kenangan_food,
        R.drawable.kopi_nako_food,
        R.drawable.kwetiau_aho,
        R.drawable.mekdi,
        R.drawable.nasi_padang,
        R.drawable.nasigoreng,
        R.drawable.obihiro_nikudon,
        R.drawable.pastry,
        R.drawable.podjok_nusantara,
        R.drawable.sate_ayam,
        R.drawable.sate_taichan_bang_yoyo,
        R.drawable.secreet_sushi,
        R.drawable.sei_sapi,
        R.drawable.warton,
        R.drawable.cremini,
    )

    /**
     * Foto Gedung untuk satu resto.
     *
     * @param url isi kolom `foto_gedung` (atau `image_url` sebagai cadangan lama)
     * @param lokal drawable yang sudah ditentukan pemanggil (mis. `localImageRes`)
     */
    fun gedung(
        id: Int,
        nama: String,
        kategori: String = "",
        url: String? = null,
        lokal: Int? = null,
    ): Any =
        url?.trim()?.takeIf { it.isNotEmpty() }
            ?: lokal
            ?: LocalRestoImages.forName(nama)
            ?: gambarKategori(kategori)
            ?: KOLAM_MENU[Math.floorMod(id, KOLAM_MENU.size)]

    /**
     * 5 foto menu populer, siap dirender berurutan.
     *
     * Kalau `menu_foto` di database baru berisi sebagian (mis. 2 URL), sisanya
     * dilengkapi drawable lokal supaya jumlahnya tetap [JUMLAH_MENU] dan tile
     * di halaman Peta tidak pernah kosong.
     */
    fun menu(id: Int, nama: String, urls: List<String>?): List<Any> {
        val dariDatabase = urls.orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(JUMLAH_MENU)

        if (dariDatabase.size >= JUMLAH_MENU) return dariDatabase

        // Sengaja MutableList<Any>: isinya campuran URL (String) dan drawable (Int).
        val hasil: MutableList<Any> = mutableListOf<Any>().apply { addAll(dariDatabase) }
        // Titik mulai rotasi: tetap untuk satu resto, beda antar resto.
        val mulai = Math.floorMod(id * 7 + nama.hashCode(), KOLAM_MENU.size)
        var langkah = 0
        while (hasil.size < JUMLAH_MENU && langkah < KOLAM_MENU.size) {
            val kandidat = KOLAM_MENU[(mulai + langkah) % KOLAM_MENU.size]
            if (!hasil.contains(kandidat)) hasil.add(kandidat)
            langkah++
        }
        // Jaring pengaman: hanya tercapai kalau KOLAM_MENU lebih kecil dari 5.
        while (hasil.size < JUMLAH_MENU) {
            hasil.add(KOLAM_MENU[hasil.size % KOLAM_MENU.size])
        }
        return hasil
    }

    /** Dua foto menu pertama — dipakai dua tile kecil di halaman Peta. */
    fun menuPeta(id: Int, nama: String, urls: List<String>?): List<Any> =
        menu(id, nama, urls).take(JUMLAH_MENU_PETA)

    /**
     * Daftar "Menu Populer" siap render: nomor, nama, perkiraan harga, foto.
     *
     * **Nama menu diambil dari nama file fotonya.** Contoh: URL
     * `.../menu/Angke/Babi%20Hong.jpg` -> "Babi Hong". Jadi tidak perlu kolom
     * baru di database: kalau fotonya diganti, namanya ikut berubah.
     *
     * **Harga tidak ada di database** — ini perkiraan yang dihitung dari kata
     * kunci nama menu (lihat [hargaPerkiraan]). Di layar ditandai sebagai
     * perkiraan, bukan daftar harga resmi resto.
     *
     * Hanya URL asli yang dipakai; resto tanpa `menu_foto` mengembalikan list
     * kosong supaya layar bisa menampilkan pesan "belum tersedia" — bukan lima
     * kartu palsu berisi nama karangan.
     */
    fun itemMenu(urls: List<String>?): List<ItemMenuPopuler> =
        urls.orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(JUMLAH_MENU)
            .mapIndexed { urutan, url ->
                val mentah = namaBerkasMenu(url)
                ItemMenuPopuler(
                    nomor = urutan + 1,
                    nama = rapikanNamaMenu(mentah),
                    harga = rupiah(hargaPerkiraan(mentah)),
                    foto = url,
                )
            }

    /** Nama file foto menu tanpa folder, tanpa ekstensi, sudah di-decode. */
    private fun namaBerkasMenu(url: String): String {
        val berkas = url.substringAfterLast('/').substringBefore('?')
        val tanpaEkstensi = berkas.substringBeforeLast('.', berkas)
        return try {
            java.net.URLDecoder.decode(tanpaEkstensi, "UTF-8")
        } catch (_: IllegalArgumentException) {
            tanpaEkstensi
        }
    }

    /** Penanda harga yang ikut tertulis di nama file, mis. "Rib Eye MB (390K)". */
    private val POLA_HARGA_DI_NAMA = Regex("""\(\s*(\d{1,3})\s*[Kk]\s*\)""")

    /**
     * "Aglio E Olio Tuna (85K)" -> "Aglio E Olio Tuna".
     *
     * Sekalian membetulkan nama file yang memakai garis bawah dan menaikkan
     * huruf pertama tiap kata ("americano" -> "Americano"), tanpa merusak
     * singkatan yang sudah kapital ("KFC", "BBQ").
     */
    private fun rapikanNamaMenu(mentah: String): String {
        val bersih = mentah
            .replace(POLA_HARGA_DI_NAMA, " ")
            .replace("_s", "'s")
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        if (bersih.isEmpty()) return "Menu"

        val kataKecil = setOf("dan", "and", "with", "di", "n", "&")
        return bersih.split(' ').mapIndexed { i, kata ->
            when {
                i > 0 && kata.lowercase() in kataKecil -> kata.lowercase()
                kata == kata.lowercase() -> kata.replaceFirstChar { it.uppercaseChar() }
                else -> kata
            }
        }.joinToString(" ")
    }

    /**
     * Perkiraan harga (dalam rupiah) dari nama menu.
     *
     * Tiga lapis:
     * 1. Harga yang memang tertulis di nama file — "(85K)" -> 85.000.
     * 2. Tabel kata kunci; yang dipakai adalah kecocokan PERTAMA, jadi urutan
     *    tabel itu penting ("rib eye" harus dicek sebelum "beef").
     * 3. 30.000 sebagai nilai tengah kalau tidak ada kata kunci yang kena.
     *
     * Nama yang menandakan porsi besar/bundling ("Paket", "Combo", "Bucket")
     * dikalikan 1,4 — kecuali kata kunci yang cocok memang sudah berupa
     * bundling, supaya tidak terhitung dua kali.
     */
    fun hargaPerkiraan(namaMentah: String): Int {
        POLA_HARGA_DI_NAMA.find(namaMentah)?.let { cocok ->
            val ribu = cocok.groupValues[1].toIntOrNull()
            if (ribu != null && ribu in 5..999) return ribu * 1_000
        }

        val teks = namaMentah.lowercase()
        val kunci = HARGA_KATA_KUNCI.firstOrNull { (kata, _) -> teks.contains(kata) }
        val dasar = kunci?.second ?: 30_000
        val sudahBundling = kunci != null && kunci.first in PENANDA_PORSI
        val nilai = if (!sudahBundling && PENANDA_PORSI.any { teks.contains(it) }) {
            (dasar * 1.4).toInt()
        } else {
            dasar
        }
        return (nilai / 1_000) * 1_000
    }

    /** "32000" -> "Rp 32.000" (pemisah ribuan gaya Indonesia). */
    private fun rupiah(nilai: Int): String {
        val angka = nilai.toString()
        val hasil = StringBuilder()
        for ((i, c) in angka.withIndex()) {
            if (i > 0 && (angka.length - i) % 3 == 0) hasil.append('.')
            hasil.append(c)
        }
        return "Rp $hasil"
    }

    /** Kata kunci -> perkiraan harga. Urutan penting: yang paling spesifik dulu. */
    private val HARGA_KATA_KUNCI = listOf(
        "tomahawk" to 390_000,
        "rib eye" to 320_000,
        "tenderloin" to 175_000,
        "sirloin" to 165_000,
        "steak" to 150_000,
        "platter" to 95_000,
        "bucket" to 95_000,
        "hidangan" to 85_000,
        "feast" to 85_000,
        "pizza" to 110_000,
        "lasagna" to 75_000,
        "sushi" to 65_000,
        "nigiri" to 55_000,
        "donburi" to 60_000,
        "ramen" to 55_000,
        "katsu" to 50_000,
        "tempura" to 45_000,
        "karage" to 35_000,
        "karaage" to 35_000,
        "furai" to 35_000,
        "martabak" to 45_000,
        "big mac" to 45_000,
        "zinger" to 40_000,
        "burger" to 45_000,
        "pasta" to 55_000,
        "spaghetti" to 55_000,
        "aglio" to 55_000,
        "kwetiau" to 45_000,
        "bakmi" to 38_000,
        "mie" to 35_000,
        "pangsit" to 32_000,
        "bakso" to 30_000,
        "soto" to 35_000,
        "bubur" to 28_000,
        "laksa" to 40_000,
        "nasi" to 32_000,
        "rice" to 35_000,
        "sate" to 40_000,
        "satay" to 40_000,
        "ayam" to 38_000,
        "chicken" to 42_000,
        "bebek" to 55_000,
        "ikan" to 45_000,
        "fish" to 45_000,
        "udang" to 55_000,
        "shrimp" to 55_000,
        "cumi" to 50_000,
        "sapi" to 65_000,
        "beef" to 65_000,
        "pork" to 60_000,
        "babi" to 60_000,
        "iga" to 75_000,
        "ribs" to 75_000,
        "soup" to 40_000,
        "bowl" to 45_000,
        "nugget" to 30_000,
        "fries" to 22_000,
        "flurry" to 22_000,
        "wings" to 35_000,
        "sandwich" to 35_000,
        "pocket" to 30_000,
        "bakut" to 35_000,
        "otak" to 25_000,
        "donat" to 20_000,
        "donut" to 20_000,
        "cake" to 45_000,
        "cheese" to 42_000,
        "croissant" to 32_000,
        "waffle" to 38_000,
        "pancake" to 38_000,
        "dessert" to 40_000,
        "ice cream" to 28_000,
        "sundae" to 25_000,
        "float" to 28_000,
        "kopi" to 25_000,
        "coffee" to 25_000,
        "americano" to 22_000,
        "latte" to 28_000,
        "cappuccino" to 28_000,
        "espresso" to 24_000,
        "macchiato" to 30_000,
        "frappe" to 32_000,
        "matcha" to 30_000,
        "taro" to 30_000,
        "choco" to 28_000,
        "chocolate" to 28_000,
        "tea" to 20_000,
        "teh" to 18_000,
        "tarik" to 20_000,
        "jus" to 22_000,
        "juice" to 22_000,
        "smoothie" to 30_000,
        "mocktail" to 32_000,
        "soda" to 20_000,
        "roti" to 22_000,
        "bread" to 25_000,
        "toast" to 28_000,
        "bakpao" to 25_000,
        "hakau" to 35_000,
    )

    /** Penanda porsi besar / bundling: harga dasar dinaikkan. */
    private val PENANDA_PORSI = listOf(
        "paket", "combo", "bucket", "platter", "hemat", "feast",
        "pack", "box", "set", "jumbo", "besar", "spesial", "komplit", "hidangan",
    )

    /**
     * Cadangan terakhir untuk Foto Gedung berdasarkan kategori resto.
     *
     * Kategori di database berbentuk kalimat ("Kedai Kopi, Roti & Minuman"),
     * jadi dicocokkan lewat kata kunci — bukan sama persis seperti versi lama
     * yang memakai "Kafe"/"Cepat Saji" sehingga praktis tidak pernah kena.
     */
    private fun gambarKategori(kategori: String): Int? {
        val k = kategori.lowercase()
        return when {
            "kopi" in k || "kafe" in k || "cafe" in k || "coffee" in k ->
                R.drawable.kopi_nako_food
            "cepat saji" in k || "burger" in k || "hamburger" in k ->
                R.drawable.mekdi
            "jepang" in k || "sushi" in k || "ramen" in k ->
                R.drawable.secreet_sushi
            "ayam" in k || "bebek" in k || "sambal" in k || "penyet" in k ->
                R.drawable.bu_yudhi
            "bakso" in k || "mie" in k || "kwetiau" in k || "noodle" in k ->
                R.drawable.bakso_food
            "sate" in k || "grill" in k || "bakar" in k ->
                R.drawable.sate_ayam
            "steak" in k || "barat" in k || "western" in k ->
                R.drawable.sei_sapi
            "warteg" in k || "tegal" in k || "indonesia" in k || "padang" in k || "nasi" in k ->
                R.drawable.nasi_padang
            else -> null
        }
    }
}

/** Foto Gedung siap render untuk satu baris tabel `restaurants`. */
val Restaurant.fotoGedungModel: Any
    get() = FotoResto.gedung(
        id = id,
        nama = name,
        kategori = category,
        url = fotoGedung ?: imageUrl,
        lokal = localImageRes,
    )

/**
 * Dua foto menu pertama siap render — dipakai dua tile kecil di halaman Peta.
 * Urutannya sama dengan dua tile pertama di tab "Menu Populer".
 */
val Restaurant.fotoMenuPetaModel: List<Any>
    get() = FotoResto.menuPeta(id, name, menuFoto)

/** Daftar "Menu Populer" (nama + perkiraan harga) untuk satu baris `restaurants`. */
val Restaurant.daftarMenuPopuler: List<ItemMenuPopuler>
    get() = FotoResto.itemMenu(menuFoto)
