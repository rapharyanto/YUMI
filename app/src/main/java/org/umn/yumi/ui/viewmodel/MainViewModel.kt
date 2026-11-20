package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** State bersama untuk navigasi tab beranda. */
class MainViewModel : ViewModel() {
    var selectedTab by mutableStateOf("For You")
}
