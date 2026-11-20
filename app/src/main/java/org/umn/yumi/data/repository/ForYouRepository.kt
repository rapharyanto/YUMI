package org.umn.yumi.data.repository

import org.umn.yumi.data.local.ForYouData
import org.umn.yumi.data.model.RestaurantDetails

class ForYouRepository {
    val categories: List<Pair<String, Int>> get() = ForYouData.categories
    val forYouList: List<Triple<Int, String, String>> get() = ForYouData.forYouList
    val forYouDetailsList: List<RestaurantDetails> get() = ForYouData.forYouDetailsList
}
