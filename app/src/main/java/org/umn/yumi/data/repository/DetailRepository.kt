package org.umn.yumi.data.repository

import org.umn.yumi.data.local.DetailData
import org.umn.yumi.data.model.RestoDetailData

class DetailRepository {
    val tabs: List<String> get() = DetailData.tabs
    fun getRestoData(restoName: String): RestoDetailData = DetailData.getRestoData(restoName)
}
