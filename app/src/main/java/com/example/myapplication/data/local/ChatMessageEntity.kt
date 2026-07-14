package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val role: String, // "user" 或 "assistant"
    val content: String,
    val recommendationIds: String = "", // 商用级：存储推荐餐品的 ID 列表 (如 "1,2,3")
    val timestamp: Long = System.currentTimeMillis()
)
