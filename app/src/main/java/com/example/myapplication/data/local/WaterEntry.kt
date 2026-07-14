package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_entries")
data class WaterEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val amountMl: Int, // 饮水量（毫升）
    val timestamp: Long = System.currentTimeMillis()
)
