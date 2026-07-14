package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meals")
data class Meal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int,
    val price: Double,
    val imageUrl: String = "",
    val category: String = "全部",
    val isFavorite: Boolean = false,
    val rating: Double = 4.8,
    val prepTime: String = "15分钟",
    val ingredients: String = "精选食材" // 新增：食材清单，如 "鸡胸肉, 西蓝花, 藜麦"
)
