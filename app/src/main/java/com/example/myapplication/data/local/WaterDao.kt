package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_entries WHERE userId = :userId AND timestamp >= :startOfDay ORDER BY timestamp DESC")
    fun getTodayWaterEntries(userId: String, startOfDay: Long): Flow<List<WaterEntry>>

    @Insert
    suspend fun insertWater(entry: WaterEntry)

    @Query("DELETE FROM water_entries WHERE userId = :userId")
    suspend fun clearWaterHistory(userId: String)
}
