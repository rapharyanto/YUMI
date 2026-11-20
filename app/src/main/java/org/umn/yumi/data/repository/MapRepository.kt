package org.umn.yumi.data.repository

import org.umn.yumi.data.model.TransportMode

class MapRepository {
    fun etaDisplay(mode: TransportMode): String = when (mode) {
        TransportMode.WALK -> "450 meter • 5 menit"
        TransportMode.MOTOR -> "850 meter • 2 menit"
        TransportMode.CAR -> "1.1 km • 4 menit"
    }

    fun navStepText(mode: TransportMode): String = when (mode) {
        TransportMode.WALK -> "Belok Kanan di Jl. Suryo no. 12"
        TransportMode.MOTOR -> "Putar Balik di U-Turn Senopati"
        TransportMode.CAR -> "Ambil Lajur Kanan ke Jl. Senopati"
    }

    fun navStepDist(mode: TransportMode): String = when (mode) {
        TransportMode.WALK -> "120 meter lagi • lalu lurus 250m"
        TransportMode.MOTOR -> "200 meter lagi • Estimasi 2 menit"
        TransportMode.CAR -> "400 meter lagi • Parkir valas tersedia"
    }
}
