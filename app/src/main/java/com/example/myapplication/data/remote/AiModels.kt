package com.example.myapplication.data.remote

import com.google.gson.annotations.SerializedName

data class ChatRequest(
    val model: String = "qwen-max", // 默认使用 qwen-max
    val messages: List<ChatMessage>,
    @SerializedName("response_format") val responseFormat: ResponseFormat? = null,
    val temperature: Double = 0.7
)

data class ChatMessage(
    val role: String,
    val content: String
)

data class ResponseFormat(
    val type: String
)

data class ChatResponse(
    val choices: List<Choice>
)

data class Choice(
    val message: ChatMessage
)

// AI 解析出的 JSON 结构 (商用级意图识别)
data class DietIntent(
    @SerializedName("max_calories") val maxCalories: Int = 2000,
    @SerializedName("min_protein") val minProtein: Int = 0,
    @SerializedName("reply_text") val replyText: String = ""
)
