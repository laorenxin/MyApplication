package com.example.myapplication.data

import com.example.myapplication.data.local.CartDao
import com.example.myapplication.data.local.CartItem
import com.example.myapplication.data.local.Meal
import kotlinx.coroutines.flow.Flow

class CartRepository(private val cartDao: CartDao) {

    fun getCartItems(userId: String): Flow<List<CartItem>> = cartDao.getCartItemsFlow(userId)

    suspend fun addToCart(userId: String, meal: Meal) {
        val existingItem = cartDao.getCartItem(userId, meal.id)
        if (existingItem != null) {
            cartDao.updateCartItem(existingItem.copy(quantity = existingItem.quantity + 1))
        } else {
            cartDao.insertCartItem(
                CartItem(
                    userId = userId,
                    mealId = meal.id,
                    mealName = meal.name,
                    price = meal.price,
                    calories = meal.calories,
                    protein = meal.protein,
                    carbs = meal.carbs,
                    fats = meal.fats,
                    imageUrl = meal.imageUrl
                )
            )
        }
    }

    suspend fun removeFromCart(cartItem: CartItem) {
        if (cartItem.quantity > 1) {
            cartDao.updateCartItem(cartItem.copy(quantity = cartItem.quantity - 1))
        } else {
            cartDao.deleteCartItem(cartItem)
        }
    }

    suspend fun deleteItem(cartItem: CartItem) {
        cartDao.deleteCartItem(cartItem)
    }

    suspend fun clearCart(userId: String) {
        cartDao.clearCart(userId)
    }
}
