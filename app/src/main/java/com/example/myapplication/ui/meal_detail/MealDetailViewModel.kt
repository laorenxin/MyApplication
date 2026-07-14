package com.example.myapplication.ui.meal_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.Meal
import com.example.myapplication.data.local.MealDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MealDetailViewModel(private val mealDao: MealDao) : ViewModel() {
    private val _meal = MutableStateFlow<Meal?>(null)
    val meal: StateFlow<Meal?> = _meal

    fun loadMeal(mealId: Int) {
        viewModelScope.launch {
            _meal.value = mealDao.getMealById(mealId)
        }
    }
}
