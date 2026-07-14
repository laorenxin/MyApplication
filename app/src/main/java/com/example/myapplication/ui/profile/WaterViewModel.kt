package com.example.myapplication.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.WaterRepository
import com.example.myapplication.data.local.WaterEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class WaterViewModel(private val waterRepository: WaterRepository) : ViewModel() {
    private val _todayWaterHistory = MutableStateFlow<List<WaterEntry>>(emptyList())
    val todayWaterHistory: StateFlow<List<WaterEntry>> = _todayWaterHistory

    fun loadTodayWater(userId: String) {
        viewModelScope.launch {
            waterRepository.getTodayWaterHistory(userId).collect {
                _todayWaterHistory.value = it
            }
        }
    }

    fun addWater(userId: String, amountMl: Int) {
        viewModelScope.launch {
            waterRepository.addWater(userId, amountMl)
        }
    }

    fun clearHistory(userId: String) {
        viewModelScope.launch {
            waterRepository.clearHistory(userId)
        }
    }
}
