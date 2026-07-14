package com.example.myapplication.data

import com.example.myapplication.data.local.ChatDao
import com.example.myapplication.data.local.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatDao: ChatDao) {
    
    fun getMessagesForUser(userId: String): Flow<List<ChatMessageEntity>> = 
        chatDao.getAllMessagesFlow(userId)

    suspend fun saveMessage(userId: String, role: String, content: String, recommendationIds: String = "") {
        chatDao.insertMessage(
            ChatMessageEntity(
                userId = userId, 
                role = role, 
                content = content,
                recommendationIds = recommendationIds
            )
        )
    }

    suspend fun clearHistory(userId: String) {
        chatDao.deleteAllMessages(userId)
    }
}
