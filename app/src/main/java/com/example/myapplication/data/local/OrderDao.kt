package com.example.myapplication.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Insert
    suspend fun insertOrder(order: Order): Long

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllOrdersFlow(userId: String): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getOrderById(id: Int): Order?

    @Update
    suspend fun updateOrder(order: Order)

    @Query("SELECT * FROM orders WHERE userId = :userId AND status != '已送达'")
    suspend fun getActiveOrders(userId: String): List<Order>

    // 商用级：按时间范围统计订单（用于报表）
    @Query("SELECT * FROM orders WHERE userId = :userId AND timestamp >= :startTime")
    fun getOrdersSince(userId: String, startTime: Long): Flow<List<Order>>
}
