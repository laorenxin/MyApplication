package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_entries WHERE userId = :userId ORDER BY timestamp DESC")
    fun getWeightEntries(userId: String): Flow<List<WeightEntry>>

    @Insert
    suspend fun insertWeight(entry: WeightEntry)

    @Query("DELETE FROM weight_entries WHERE userId = :userId")
    suspend fun clearWeightHistory(userId: String)
}
