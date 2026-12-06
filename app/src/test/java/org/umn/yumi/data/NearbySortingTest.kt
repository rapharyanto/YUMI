package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.umn.yumi.data.model.Restaurant
import org.umn.yumi.ui.viewmodel.NearbyViewModel

class NearbySortingTest {

    private fun resto(id: Int, name: String, lat: Double?, lng: Double?, rating: Double = 4.5) =
        Restaurant(
            id = id,
            name = name,
            category = "Restoran",
            openingHours = "Mo-Su 10:00-22:00",
            location = "Gading Serpong",
            rating = rating,
            lat = lat,
            lng = lng,
        )

    @Test
    fun `urutkanTerdekat mengurutkan dari KM paling dekat ke paling jauh dari lokasi user`() {
        val userLat = -6.2562
        val userLng = 106.6186

        val jauh = resto(1, "Jauh", -6.2325, 106.6320, rating = 5.0)
        val dekat = resto(2, "Dekat", -6.2568, 106.6190, rating = 4.2)
        val sedang = resto(3, "Sedang", -6.2478, 106.6254, rating = 4.8)
        val tanpaKoordinat = resto(4, "Tanpa Koordinat", null, null, rating = 5.0)

        val hasil = NearbyViewModel.urutkanTerdekat(
            listOf(jauh, tanpaKoordinat, sedang, dekat),
            userLat,
            userLng,
        )

        assertEquals(
            listOf("Dekat", "Sedang", "Jauh", "Tanpa Koordinat"),
            hasil.map { it.name },
        )
    }
}
