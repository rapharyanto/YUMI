package org.umn.yumi.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.umn.yumi.data.repository.TautanResto

/** Tautan share harus mengarah ke resto yang benar saat aplikasi dibuka. */
class TautanRestoTest {

    @Test
    fun `skema yumi membaca id dari host resto`() {
        assertEquals(12, TautanResto.idDari("resto", listOf("12")))
    }

    @Test
    fun `tautan https membaca id dari segmen kedua`() {
        assertEquals(7, TautanResto.idDari("yumi.app", listOf("resto", "7")))
    }

    @Test
    fun `tautan tanpa id valid mengembalikan null`() {
        assertNull(TautanResto.idDari("resto", listOf("abc")))
        assertNull(TautanResto.idDari("resto", emptyList()))
        assertNull(TautanResto.idDari("yumi.app", listOf("resto")))
        assertNull(TautanResto.idDari("contoh.com", listOf("lain", "3")))
    }
}
