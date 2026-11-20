package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.yumi.data.model.RestoDetailData
import org.umn.yumi.data.repository.DetailRepository

class DetailViewModel : ViewModel() {

    private val repository = DetailRepository()

    var selectedTab by mutableStateOf("Menu Populer")

    val tabs: List<String> get() = repository.tabs

    fun getRestoData(restoName: String): RestoDetailData = repository.getRestoData(restoName)
}
