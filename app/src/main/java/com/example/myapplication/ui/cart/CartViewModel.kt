package com.example.myapplication.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.AddressRepository
import com.example.myapplication.data.CartRepository
import com.example.myapplication.data.OrderRepository
import com.example.myapplication.data.local.Address
import com.example.myapplication.data.local.CartItem
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.util.AnalyticsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CartUiState(
    val items: List<CartItem> = emptyList(),
    val totalPrice: Double = 0.0,
    val totalCalories: Int = 0,
    val totalProtein: Int = 0,
    val totalCarbs: Int = 0,
    val totalFats: Int = 0,
    val isLoading: Boolean = false,
    val isPaying: Boolean = false, // 模拟支付跳转状态
    val orderSuccess: Boolean = false,
    val errorMessage: String? = null
)

class CartViewModel(
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
    private val addressRepository: AddressRepository,
    private val userPrefs: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CartUiState())
    val uiState: StateFlow<CartUiState> = _uiState

    init {
        viewModelScope.launch {
            userPrefs.userProfileFlow.collect { profile ->
                if (profile.userId.isNotEmpty()) {
                    observeCart(profile.userId)
                }
            }
        }
    }

    private suspend fun observeCart(userId: String) {
        cartRepository.getCartItems(userId).collect { items ->
            val total = items.sumOf { it.price * it.quantity }
            val cal = items.sumOf { it.calories * it.quantity }
            val protein = items.sumOf { it.protein * it.quantity }
            val carbs = items.sumOf { it.carbs * it.quantity }
            val fats = items.sumOf { it.fats * it.quantity }
            
            _uiState.update { it.copy(
                items = items, 
                totalPrice = total, 
                totalCalories = cal, 
                totalProtein = protein,
                totalCarbs = carbs,
                totalFats = fats
            ) }
        }
    }

    fun updateQuantity(item: CartItem, increase: Boolean) {
        viewModelScope.launch {
            if (increase) {
                cartRepository.addToCart(item.userId, com.example.myapplication.data.local.Meal(
                    id = item.mealId,
                    name = item.mealName,
                    description = "",
                    price = item.price,
                    calories = item.calories,
                    protein = item.protein,
                    carbs = item.carbs,
                    fats = item.fats,
                    imageUrl = item.imageUrl
                ))
            } else {
                cartRepository.removeFromCart(item)
            }
        }
    }

    fun removeItem(item: CartItem) {
        viewModelScope.launch { cartRepository.deleteItem(item) }
    }

    fun checkout(selectedAddress: Address?, paymentMethod: String) {
        val currentState = _uiState.value
        if (currentState.items.isEmpty()) return
        if (selectedAddress == null) {
            _uiState.update { it.copy(errorMessage = "请先选择收货地址") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isPaying = true) }
            try {
                // 模拟支付跳转过程 (商用级体验)
                delay(2000) 
                
                val userId = currentState.items.first().userId
                val addrStr = "${selectedAddress.receiverName} ${selectedAddress.phoneNumber} ${selectedAddress.detailAddress}"
                
                val combinedMealNames = currentState.items.joinToString(", ") { "${it.mealName}x${it.quantity}" }
                
                // 1. 提交订单
                orderRepository.placeOrder(
                    userId = userId,
                    mealName = combinedMealNames,
                    price = currentState.totalPrice,
                    calories = currentState.totalCalories,
                    protein = currentState.totalProtein,
                    address = addrStr,
                    paymentMethod = paymentMethod
                )

                // 2. 发放积分
                val earnedPoints = (currentState.totalPrice / 10).toInt().coerceAtLeast(1)
                userPrefs.addPoints(earnedPoints)

                // 3. 埋点
                AnalyticsHelper.logEvent("purchase_success", mapOf(
                    "amount" to currentState.totalPrice,
                    "method" to paymentMethod,
                    "items_count" to currentState.items.size
                ))

                cartRepository.clearCart(userId)
                _uiState.update { it.copy(orderSuccess = true, isLoading = false, isPaying = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "支付失败，请重试", isLoading = false, isPaying = false) }
            }
        }
    }

    fun dismissDialog() = _uiState.update { it.copy(orderSuccess = false) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }
}
