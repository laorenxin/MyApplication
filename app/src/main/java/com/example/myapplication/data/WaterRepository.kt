package com.example.myapplication.data

import com.example.myapplication.data.local.WaterDao
import com.example.myapplication.data.local.WaterEntry
import kotlinx.coroutines.flow.Flow
import java.util.*

class WaterRepository(private val waterDao: WaterDao) {
    
    fun getTodayWaterHistory(userId: String): Flow<List<WaterEntry>> {
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return waterDao.getTodayWaterEntries(userId, startOfDay)
    }

    suspend fun addWater(userId: String, amountMl: Int) {
        waterDao.insertWater(WaterEntry(userId = userId, amountMl = amountMl))
    }

    suspend fun clearHistory(userId: String) {
        waterDao.clearWaterHistory(userId)
    }
}
