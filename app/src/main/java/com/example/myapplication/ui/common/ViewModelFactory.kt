package com.example.myapplication.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.*
import com.example.myapplication.data.local.MealDao
import com.example.myapplication.data.local.OrderDao
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.ui.cart.CartViewModel
import com.example.myapplication.ui.chat.ChatViewModel
import com.example.myapplication.ui.discovery.DiscoveryViewModel
import com.example.myapplication.ui.login.LoginViewModel
import com.example.myapplication.ui.meal_detail.MealDetailViewModel
import com.example.myapplication.ui.onboarding.OnboardingViewModel
import com.example.myapplication.ui.order_detail.OrderDetailViewModel
import com.example.myapplication.ui.profile.FavoritesViewModel
import com.example.myapplication.ui.profile.WeightViewModel
import com.example.myapplication.ui.profile.WaterViewModel
import com.example.myapplication.ui.profile.ProfileViewModel

class ViewModelFactory(
    private val userRepository: UserRepository? = null,
    private val dietRepository: DietRepository? = null,
    private val orderRepository: OrderRepository? = null,
    private val addressRepository: AddressRepository? = null,
    private val chatRepository: ChatRepository? = null,
    private val cartRepository: CartRepository? = null,
    private val weightRepository: WeightRepository? = null,
    private val waterRepository: WaterRepository? = null,
    private val userPreferencesRepository: UserPreferencesRepository? = null,
    private val mealDao: MealDao? = null,
    private val orderDao: OrderDao? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(LoginViewModel::class.java) -> {
                LoginViewModel(userRepository!!, userPreferencesRepository!!) as T
            }
            modelClass.isAssignableFrom(OnboardingViewModel::class.java) -> {
                OnboardingViewModel(userPreferencesRepository!!) as T
            }
            modelClass.isAssignableFrom(ChatViewModel::class.java) -> {
                ChatViewModel(
                    dietRepository!!, 
                    orderRepository!!, 
                    addressRepository!!, 
                    chatRepository!!, 
                    userPreferencesRepository!!,
                    cartRepository!!
                ) as T
            }
            modelClass.isAssignableFrom(DiscoveryViewModel::class.java) -> {
                DiscoveryViewModel(mealDao!!, userPreferencesRepository!!) as T
            }
            modelClass.isAssignableFrom(MealDetailViewModel::class.java) -> {
                MealDetailViewModel(mealDao!!) as T
            }
            modelClass.isAssignableFrom(FavoritesViewModel::class.java) -> {
                FavoritesViewModel(mealDao!!) as T
            }
            modelClass.isAssignableFrom(CartViewModel::class.java) -> {
                CartViewModel(cartRepository!!, orderRepository!!, addressRepository!!, userPreferencesRepository!!) as T
            }
            modelClass.isAssignableFrom(OrderDetailViewModel::class.java) -> {
                OrderDetailViewModel(orderDao!!) as T
            }
            modelClass.isAssignableFrom(WeightViewModel::class.java) -> {
                WeightViewModel(weightRepository!!) as T
            }
            modelClass.isAssignableFrom(WaterViewModel::class.java) -> {
                WaterViewModel(waterRepository!!) as T
            }
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> {
                ProfileViewModel(orderDao!!, userPreferencesRepository!!) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
