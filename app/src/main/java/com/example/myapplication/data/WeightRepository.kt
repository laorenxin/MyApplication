package com.example.myapplication.data

import com.example.myapplication.data.local.WeightDao
import com.example.myapplication.data.local.WeightEntry
import kotlinx.coroutines.flow.Flow

class WeightRepository(private val weightDao: WeightDao) {
    
    fun getWeightHistory(userId: String): Flow<List<WeightEntry>> = 
        weightDao.getWeightEntries(userId)

    suspend fun addWeightEntry(userId: String, weight: Float) {
        weightDao.insertWeight(WeightEntry(userId = userId, weight = weight))
    }

    suspend fun clearHistory(userId: String) {
        weightDao.clearWeightHistory(userId)
    }
}
