package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.yumi.data.model.TransportMode
import org.umn.yumi.data.repository.MapRepository

class MapLocationViewModel : ViewModel() {

    private val repository = MapRepository()

    var selectedMode by mutableStateOf(TransportMode.WALK)
    var isNavigating by mutableStateOf(false)
    var isSoundOn by mutableStateOf(true)
    var showArrivalModal by mutableStateOf(false)

    val etaDisplay: String get() = repository.etaDisplay(selectedMode)
    val navStepText: String get() = repository.navStepText(selectedMode)
    val navStepDist: String get() = repository.navStepDist(selectedMode)
}
