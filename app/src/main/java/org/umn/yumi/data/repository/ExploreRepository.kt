package org.umn.yumi.data.repository

import org.umn.yumi.data.local.ExploreData
import org.umn.yumi.data.model.ExploreReview

class ExploreRepository {
    val reviews: List<ExploreReview> get() = ExploreData.reviews
    val filters: List<String> get() = ExploreData.filters
}
