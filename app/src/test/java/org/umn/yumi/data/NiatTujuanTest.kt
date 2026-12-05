package org.umn.yumi.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.yumi.data.repository.NiatTujuan

/**
 * Ucapan "mau ke resto X" harus membuka halaman detail, sedangkan pertanyaan
 * biasa ("resto apa yang enak?") tidak boleh.
 */
class NiatTujuanTest {

    @Test
    fun `permintaan diantar dikenali`() {
        assertTrue(NiatTujuan.adaNiat("yaudah gw mau ke resto bakso samrat sepertinya menarik"))
        assertTrue(NiatTujuan.adaNiat("tolong arahin ya ke hokben"))
        assertTrue(NiatTujuan.adaNiat("pengen ke kopi kenangan"))
        assertTrue(NiatTujuan.adaNiat("mampir ke babah ramu dong"))
    }

    @Test
    fun `pertanyaan biasa tidak dianggap permintaan`() {
        assertFalse(NiatTujuan.adaNiat("resto apa yang enak di gading serpong?"))
        assertFalse(NiatTujuan.adaNiat("ada kopi dekat sini?"))
        assertFalse(NiatTujuan.adaNiat("halo"))
        assertFalse(NiatTujuan.adaNiat(""))
    }
}
