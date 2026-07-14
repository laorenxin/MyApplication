package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cart_items")
data class CartItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val mealId: Int,
    val mealName: String,
    val price: Double,
    val calories: Int,
    val protein: Int,
    val carbs: Int,     // 新增
    val fats: Int,      // 新增
    val imageUrl: String,
    var quantity: Int = 1
)
