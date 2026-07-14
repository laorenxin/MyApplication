package com.example.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "addresses")
data class Address(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String, // 关联用户的唯一标识
    val receiverName: String,
    val phoneNumber: String,
    val detailAddress: String,
    val isDefault: Boolean = false
)
