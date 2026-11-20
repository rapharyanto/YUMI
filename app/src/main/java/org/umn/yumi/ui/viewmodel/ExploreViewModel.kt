package org.umn.yumi.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.umn.yumi.data.model.ExploreReview
import org.umn.yumi.data.repository.ExploreRepository

class ExploreViewModel : ViewModel() {

    private val repository = ExploreRepository()

    var query by mutableStateOf("")
    var selectedFilter by mutableStateOf("Terbaru")

    val reviews: List<ExploreReview> get() = repository.reviews
    val filters: List<String> get() = repository.filters

    val visibleReviews: List<ExploreReview>
        get() = reviews.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.place.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true) ||
                it.restoName.contains(query, ignoreCase = true)
        }
}
