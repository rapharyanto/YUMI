package org.umn.yumi.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

/**
 * Arah hadap perangkat menurut sensor gerak.
 *
 * [derajat] = azimuth kompas (0 = utara, 90 = timur), atau null kalau sensor
 * belum/tidak memberi data. [akurasi] mengikuti skala SensorManager (0..3);
 * kalau rendah, UI menampilkan saran "gerakkan HP membentuk angka 8" seperti
 * Google Maps saat kompasnya perlu dikalibrasi.
 */
data class ArahKompas(
    val derajat: Float? = null,
    val akurasi: Int = TIDAK_ADA,
    val tersedia: Boolean = false,
    /** true kalau sensor yang dipakai sudah memakai giroskop (lebih halus). */
    val pakaiGiroskop: Boolean = false,
) {
    companion object {
        const val TIDAK_ADA = 0
        const val RENDAH = 1
        const val SEDANG = 2
        const val TINGGI = 3
    }
}

/**
 * Baca arah hadap HP dari sensor.
 *
 * Urutan sensor yang dicoba:
 * 1. `TYPE_ROTATION_VECTOR` — gabungan akselerometer + **giroskop** +
 *    magnetometer. Ini yang paling halus dan paling tahan goyangan, jadi
 *    dipakai kalau perangkat punya.
 * 2. `TYPE_GEOMAGNETIC_ROTATION_VECTOR` — tanpa giroskop, lebih hemat daya.
 * 3. Akselerometer + magnetometer manual — cadangan untuk perangkat lama.
 *
 * Sudut layar (portrait/landscape) ikut dikoreksi lewat
 * `remapCoordinateSystem`, jadi arahnya tetap benar kalau HP diputar.
 *
 * @param aktif false = sensor tidak didaftarkan sama sekali (hemat baterai).
 */
@Composable
fun rememberArahKompas(aktif: Boolean = true): ArahKompas {
    val context = LocalContext.current
    var hasil by remember { mutableStateOf(ArahKompas()) }

    DisposableEffect(aktif) {
        if (!aktif) return@DisposableEffect onDispose { }

        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: return@DisposableEffect onDispose { }

        val sensorRotasi = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val sensorGeomagnetik = manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val sensorAksel = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val sensorMagnet = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val handler = Handler(Looper.getMainLooper())

        // --- matriks kerja (dipakai ulang, supaya tidak alokasi tiap event) ---
        val matriks = FloatArray(9)
        val matriksSementara = FloatArray(9)
        val sudut = FloatArray(3)
        val aksel = FloatArray(3)
        val magnet = FloatArray(3)
        var punyaAksel = false
        var punyaMagnet = false

        var terakhirDerajat = Float.NaN
        var terakhirMs = 0L
        var akurasiTerakhir = ArahKompas.TIDAK_ADA

        /** Terapkan koreksi rotasi layar lalu ambil azimuth. */
        fun azimuthDari(m: FloatArray): Float {
            val rotasi = rotasiLayar(context)
            val (sumbuX, sumbuY) = when (rotasi) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(m, sumbuX, sumbuY, matriksSementara)
            SensorManager.getOrientation(matriksSementara, sudut)
            var derajat = Math.toDegrees(sudut[0].toDouble()).toFloat()
            if (derajat < 0f) derajat += 360f
            return derajat % 360f
        }

        /** Kirim nilai baru ke Compose, tapi jangan banjiri tiap milidetik. */
        fun laporkan(derajat: Float) {
            val sekarang = SystemClock.elapsedRealtime()
            if (sekarang - terakhirMs < 60) return
            if (!terakhirDerajat.isNaN()) {
                var beda = abs(derajat - terakhirDerajat)
                if (beda > 180f) beda = 360f - beda
                if (beda < 1f) return
            }
            terakhirMs = sekarang
            terakhirDerajat = derajat
            hasil = ArahKompas(
                derajat = derajat,
                akurasi = akurasiTerakhir,
                tersedia = true,
                pakaiGiroskop = sensorRotasi != null,
            )
        }

        val pendengar = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(matriks, event.values)
                        laporkan(azimuthDari(matriks))
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, aksel, 0, 3)
                        punyaAksel = true
                        if (punyaMagnet && hitungDariAkselMagnet()) return
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magnet, 0, 3)
                        punyaMagnet = true
                        if (punyaAksel && hitungDariAkselMagnet()) return
                    }
                }
            }

            /** Jalur cadangan: hitung matriks dari akselerometer + magnetometer. */
            fun hitungDariAkselMagnet(): Boolean {
                if (!SensorManager.getRotationMatrix(matriks, null, aksel, magnet)) return false
                laporkan(azimuthDari(matriks))
                return true
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // Skala SensorManager: -1 tidak terpercaya, 0 tidak akurat, 1-3 naik.
                akurasiTerakhir = when {
                    accuracy <= 0 -> ArahKompas.RENDAH
                    accuracy == 1 -> ArahKompas.RENDAH
                    accuracy == 2 -> ArahKompas.SEDANG
                    else -> ArahKompas.TINGGI
                }
            }
        }

        val terpasang = when {
            sensorRotasi != null -> manager.registerListener(
                pendengar, sensorRotasi, SensorManager.SENSOR_DELAY_UI, handler,
            )

            sensorGeomagnetik != null -> manager.registerListener(
                pendengar, sensorGeomagnetik, SensorManager.SENSOR_DELAY_UI, handler,
            )

            sensorAksel != null && sensorMagnet != null -> {
                manager.registerListener(pendengar, sensorAksel, SensorManager.SENSOR_DELAY_UI, handler)
                manager.registerListener(pendengar, sensorMagnet, SensorManager.SENSOR_DELAY_UI, handler)
            }

            else -> false
        }

        if (!terpasang) {
            return@DisposableEffect onDispose { }
        }

        onDispose {
            manager.unregisterListener(pendengar)
            handler.removeCallbacksAndMessages(null)
        }
    }

    return hasil
}

/** Rotasi layar sekarang (portrait = 0). */
@Suppress("DEPRECATION")
private fun rotasiLayar(context: Context): Int {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return Surface.ROTATION_0
    return try {
        wm.defaultDisplay.rotation
    } catch (e: Exception) {
        Surface.ROTATION_0
    }
}
