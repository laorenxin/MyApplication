package com.example.myapplication.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.Meal
import com.example.myapplication.data.local.MealDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class FavoritesViewModel(private val mealDao: MealDao) : ViewModel() {
    private val _favoriteMeals = MutableStateFlow<List<Meal>>(emptyList())
    val favoriteMeals: StateFlow<List<Meal>> = _favoriteMeals

    fun loadFavorites() {
        viewModelScope.launch {
            _favoriteMeals.value = mealDao.getFavoriteMeals()
        }
    }

    fun toggleFavorite(meal: Meal) {
        viewModelScope.launch {
            val updatedMeal = meal.copy(isFavorite = !meal.isFavorite)
            mealDao.updateMeal(updatedMeal)
            loadFavorites()
        }
    }
}
