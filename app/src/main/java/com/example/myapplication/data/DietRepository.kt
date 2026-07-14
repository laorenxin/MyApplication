package com.example.myapplication.data

import com.example.myapplication.data.local.Meal
import com.example.myapplication.data.local.MealDao
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.data.remote.AiService
import com.example.myapplication.data.remote.ChatMessage
import com.example.myapplication.data.remote.ChatRequest
import com.example.myapplication.data.remote.ChatResponse
import com.example.myapplication.data.remote.DietIntent
import com.example.myapplication.data.remote.ResponseFormat
import com.google.gson.Gson
import kotlinx.coroutines.flow.first

class DietRepository(
    private val mealDao: MealDao,
    private val aiService: AiService,
    private val userPrefs: UserPreferencesRepository
) {
    private val gson = Gson()
    // API Key
    private val apiKey = "Bearer sk-ws-H.EDIPEPX.F1hf.MEUCIQCAg1Pdv1g3XwP-WfBFVl-reSqrd_49PHxFyN-PMQFxzwIgDdAyBwHf1ysle5tWwYhFDK2RZqzJ40krW_u4D73n6jk"

    fun getAiService() = aiService
    fun getApiKey() = apiKey
    
    suspend fun getAllMeals(): List<Meal> = mealDao.getAllMeals()

    // 预置数据函数
    suspend fun preseedDatabase() {
        if (mealDao.getCount() == 0) {
            val dummyMeals = listOf(
                Meal(
                    name = "减脂：清蒸龙利鱼", 
                    description = "高蛋白低热量，健身首选。", 
                    calories = 280, protein = 40, carbs = 5, fats = 4, price = 35.0, 
                    imageUrl = "https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2", 
                    category = "减脂",
                    rating = 4.9
                ),
                Meal(
                    name = "增肌：黑椒牛排能量碗", 
                    description = "优质碳水+红肉，补充能量。", 
                    calories = 650, protein = 45, carbs = 60, fats = 15, price = 58.0, 
                    imageUrl = "https://images.unsplash.com/photo-1546069901-ba9599a7e63c", 
                    category = "增肌",
                    rating = 4.8
                ),
                Meal(
                    name = "低碳：凯撒沙拉", 
                    description = "新鲜蔬菜搭配特制酱汁。", 
                    calories = 210, protein = 12, carbs = 10, fats = 18, price = 28.0, 
                    imageUrl = "https://images.unsplash.com/photo-1512621776951-a57141f2eefd", 
                    category = "低碳",
                    rating = 4.7
                )
            )
            mealDao.insertAll(dummyMeals)
        }
    }
}
