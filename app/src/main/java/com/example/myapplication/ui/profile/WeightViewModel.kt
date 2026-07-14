package com.example.myapplication.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.WeightRepository
import com.example.myapplication.data.local.WeightEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class WeightViewModel(private val weightRepository: WeightRepository) : ViewModel() {
    private val _weightHistory = MutableStateFlow<List<WeightEntry>>(emptyList())
    val weightHistory: StateFlow<List<WeightEntry>> = _weightHistory

    fun loadWeightHistory(userId: String) {
        viewModelScope.launch {
            weightRepository.getWeightHistory(userId).collect {
                _weightHistory.value = it
            }
        }
    }

    fun addWeight(userId: String, weight: Float) {
        viewModelScope.launch {
            weightRepository.addWeightEntry(userId, weight)
        }
    }

    fun clearHistory(userId: String) {
        viewModelScope.launch {
            weightRepository.clearHistory(userId)
        }
    }
}
