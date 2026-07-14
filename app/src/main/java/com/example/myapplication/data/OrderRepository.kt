package com.example.myapplication.data

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.example.myapplication.MainActivity
import com.example.myapplication.data.local.Order
import com.example.myapplication.data.local.OrderDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class OrderRepository(
    private val orderDao: OrderDao,
    private val context: Context
) {
    private val repositoryScope = CoroutineScope(Dispatchers.IO)
    
    fun getAllOrdersFlow(userId: String): Flow<List<Order>> = orderDao.getAllOrdersFlow(userId)

    suspend fun placeOrder(
        userId: String, 
        mealName: String, 
        price: Double, 
        calories: Int, 
        protein: Int, 
        address: String,
        paymentMethod: String
    ) {
        val order = Order(
            userId = userId,
            mealName = mealName, 
            price = price, 
            calories = calories, 
            protein = protein, 
            address = address,
            paymentMethod = paymentMethod,
            status = "已支付"
        )
        val orderId = orderDao.insertOrder(order).toInt()
        simulateOrderFlow(orderId)
    }

    private fun simulateOrderFlow(orderId: Int) {
        repositoryScope.launch {
            delay(5000)
            val order1 = orderDao.getOrderById(orderId) ?: return@launch
            updateAndNotify(order1.copy(status = "厨房制作中"))
            
            delay(10000)
            val order2 = orderDao.getOrderById(orderId) ?: return@launch
            updateAndNotify(order2.copy(status = "骑手配送中"))
            
            delay(15000)
            val order3 = orderDao.getOrderById(orderId) ?: return@launch
            updateAndNotify(order3.copy(status = "已送达"))
        }
    }

    private suspend fun updateAndNotify(order: Order) {
        orderDao.updateOrder(order)
        sendNotification(
            title = "订单状态更新", 
            message = "您的订单 [#${order.id}] 状态已变更为: ${order.status}",
            orderId = order.id
        )
    }

    private fun sendNotification(title: String, message: String, orderId: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // 商用级：配置深度链接 Deep Link
        val intent = Intent(
            Intent.ACTION_VIEW,
            "smartdiet://order_detail/$orderId".toUri(),
            context,
            MainActivity::class.java
        )
        
        val pendingIntent = PendingIntent.getActivity(
            context, 
            orderId, 
            intent, 
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, "ORDER_CHANNEL")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH) // 提升优先级
            .setAutoCancel(true)
            .setContentIntent(pendingIntent) // 设置点击跳转
        
        notificationManager.notify(orderId, builder.build())
    }
}
