package com.example.myapplication.data.remote

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface AiService {
    // 修正：直接写具体动作。Base URL 在 MainActivity 中定义为 .../v1/
    @POST("chat/completions")
    suspend fun getDietIntent(
        @Header("Authorization") token: String,
        @Body request: ChatRequest
    ): ChatResponse
}
