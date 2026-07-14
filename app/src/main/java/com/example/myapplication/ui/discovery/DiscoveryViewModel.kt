package com.example.myapplication.ui.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.Meal
import com.example.myapplication.data.local.MealDao
import com.example.myapplication.data.local.UserPreferencesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DiscoveryUiState(
    val meals: List<Meal> = emptyList(),
    val categories: List<String> = listOf("全部", "减脂", "增肌", "低碳", "高蛋白"),
    val selectedCategory: String = "全部",
    val searchQuery: String = "",
    val searchHistory: List<String> = emptyList(), // 持久化数据
    val sortOrder: String = "id",
    val minCalories: Int = 0,
    val maxCalories: Int = 1000,
    val minPrice: Double = 0.0,
    val maxPrice: Double = 200.0,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val showOrderSuccess: Boolean = false,
    val errorMessage: String? = null
)

class DiscoveryViewModel(
    private val mealDao: MealDao,
    private val userPrefs: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = _uiState

    private var searchJob: Job? = null

    init {
        observeSearchHistory()
        loadMeals()
    }

    private fun observeSearchHistory() {
        viewModelScope.launch {
            userPrefs.userProfileFlow.collect { profile ->
                _uiState.update { it.copy(searchHistory = profile.searchHistory) }
            }
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
        loadMeals()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(500) // 商用级防抖
            if (query.isNotBlank()) {
                userPrefs.addSearchTerm(query) // 真正持久化
            }
            loadMeals()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            userPrefs.clearSearchHistory()
        }
    }

    fun updateFilters(minCal: Int, maxCal: Int, minP: Double, maxP: Double) {
        _uiState.update { it.copy(
            minCalories = minCal,
            maxCalories = maxCal,
            minPrice = minP,
            maxPrice = maxP
        ) }
        loadMeals()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            loadMeals()
            delay(600)
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun updateSortOrder(order: String) {
        _uiState.update { it.copy(sortOrder = order) }
        loadMeals()
    }

    fun toggleFavorite(meal: Meal) {
        viewModelScope.launch {
            mealDao.updateMeal(meal.copy(isFavorite = !meal.isFavorite))
            loadMeals()
        }
    }

    fun dismissSuccessDialog() = _uiState.update { it.copy(showOrderSuccess = false) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    private fun loadMeals() {
        viewModelScope.launch {
            val s = _uiState.value
            _uiState.update { it.copy(isLoading = s.meals.isEmpty()) }
            try {
                val result = mealDao.advancedSearch(
                    category = s.selectedCategory,
                    query = s.searchQuery,
                    minCal = s.minCalories,
                    maxCal = s.maxCalories,
                    minPrice = s.minPrice,
                    maxPrice = s.maxPrice,
                    orderBy = s.sortOrder
                )
                _uiState.update { it.copy(meals = result, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "加载失败，请检查网络") }
            }
        }
    }
}
