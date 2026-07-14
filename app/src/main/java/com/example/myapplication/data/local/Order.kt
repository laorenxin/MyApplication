package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val mealName: String,
    val price: Double,
    val calories: Int,
    val protein: Int,
    val address: String,
    val paymentMethod: String = "微信支付", // 新增：支付方式
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "已支付",
    val rating: Int = 0
)
