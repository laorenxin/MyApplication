package com.example.myapplication.ui.order_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.Order
import com.example.myapplication.data.local.OrderDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class OrderDetailViewModel(private val orderDao: OrderDao) : ViewModel() {
    private val _order = MutableStateFlow<Order?>(null)
    val order: StateFlow<Order?> = _order

    fun loadOrder(orderId: Int) {
        viewModelScope.launch {
            _order.value = orderDao.getOrderById(orderId)
        }
    }

    fun rateOrder(orderId: Int, rating: Int) {
        viewModelScope.launch {
            val currentOrder = orderDao.getOrderById(orderId)
            currentOrder?.let {
                val updatedOrder = it.copy(rating = rating)
                orderDao.updateOrder(updatedOrder)
                _order.value = updatedOrder
            }
        }
    }
}
