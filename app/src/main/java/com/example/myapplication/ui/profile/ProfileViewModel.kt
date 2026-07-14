package com.example.myapplication.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.OrderRepository
import com.example.myapplication.data.local.Order
import com.example.myapplication.data.local.OrderDao
import com.example.myapplication.data.local.UserProfile
import com.example.myapplication.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

data class ProfileUiState(
    val userProfile: UserProfile = UserProfile(),
    val recentOrders: List<Order> = emptyList(),
    val weeklyIntake: List<Float> = List(7) { 0f },
    val todayCalories: Int = 0,
    val todayProtein: Int = 0,
    val isLoading: Boolean = false
)

class ProfileViewModel(
    private val orderDao: OrderDao,
    private val userPrefs: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            // 1. 观察用户信息
            userPrefs.userProfileFlow.collect { profile ->
                _uiState.update { it.copy(userProfile = profile) }
                if (profile.userId.isNotEmpty()) {
                    loadOrderStatistics(profile.userId)
                }
            }
        }
    }

    private fun loadOrderStatistics(userId: String) {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.add(Calendar.DAY_OF_YEAR, -6)
            val startTime = calendar.timeInMillis

            // 2. 观察过去7天的订单
            orderDao.getOrdersSince(userId, startTime).collect { orders ->
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                }.timeInMillis

                val todayOrders = orders.filter { it.timestamp >= today }
                
                // 计算今日摄入
                val todayCal = todayOrders.sumOf { it.calories }
                val todayProtein = todayOrders.sumOf { it.protein }

                // 计算过去7天趋势
                val trend = mutableListOf<Float>()
                for (i in 0..6) {
                    val dayStart = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                        add(Calendar.DAY_OF_YEAR, - (6 - i))
                    }.timeInMillis
                    val dayEnd = dayStart + 86400000L
                    val dayOrders = orders.filter { it.timestamp in dayStart until dayEnd }
                    trend.add(dayOrders.sumOf { it.calories }.toFloat())
                }

                _uiState.update { it.copy(
                    recentOrders = orders.sortedByDescending { o -> o.timestamp }.take(5),
                    weeklyIntake = trend,
                    todayCalories = todayCal,
                    todayProtein = todayProtein,
                    isLoading = false
                ) }
            }
        }
    }

    fun logout(onLogout: () -> Unit) {
        viewModelScope.launch {
            userPrefs.setLoginSession("", false)
            onLogout()
        }
    }
}
