package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.data.repository.PencarianResto

/** Kotak pencarian Jelajah harus menyaring seluruh katalog database. */
class PencarianRestoTest {

    private fun resto(
        nama: String,
        kategori: String = "Restoran",
        alamat: String? = null,
        tag: List<String> = emptyList(),
    ) = Restaurant(
        id = nama.hashCode(),
        name = nama,
        category = kategori,
        openingHours = "24/7",
        location = "Gading Serpong",
        address = alamat,
        rating = 4.5,
        tags = tag,
    )

    private val katalog = listOf(
        resto("Bakso Solo Samrat", "Restoran", "Jl. Boulevard Raya"),
        resto("Kopi Kenangan", "Kafe", "Ruko Bolsena", listOf("coffee shop")),
        resto("Hokben", "Cepat Saji", "Summarecon Mall"),
    )

    @Test
    fun `query kosong mengembalikan semua resto`() {
        assertEquals(3, PencarianResto.saring(katalog, "").size)
        assertEquals(3, PencarianResto.saring(katalog, "   ").size)
    }

    @Test
    fun `cari berdasarkan nama`() {
        val hasil = PencarianResto.saring(katalog, "bakso")
        assertEquals(1, hasil.size)
        assertEquals("Bakso Solo Samrat", hasil.first().name)
    }

    @Test
    fun `cari berdasarkan kategori alamat dan tag`() {
        assertEquals(1, PencarianResto.saring(katalog, "kafe").size)
        assertEquals(1, PencarianResto.saring(katalog, "summarecon").size)
        assertEquals(1, PencarianResto.saring(katalog, "coffee").size)
    }

    @Test
    fun `tidak peka huruf besar kecil`() {
        assertEquals(1, PencarianResto.saring(katalog, "HOKBEN").size)
    }

    @Test
    fun `kata yang tidak ada menghasilkan daftar kosong`() {
        assertTrue(PencarianResto.saring(katalog, "xyzzy").isEmpty())
    }
}
