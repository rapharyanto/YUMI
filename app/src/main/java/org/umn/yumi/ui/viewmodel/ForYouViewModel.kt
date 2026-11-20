package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.yumi.data.model.RestaurantDetails
import org.umn.yumi.data.repository.ForYouRepository

class ForYouViewModel : ViewModel() {

    private val repository = ForYouRepository()

    val categories: List<Pair<String, Int>> get() = repository.categories
    val forYouList: List<Triple<Int, String, String>> get() = repository.forYouList
    val forYouDetailsList: List<RestaurantDetails> get() = repository.forYouDetailsList
}
