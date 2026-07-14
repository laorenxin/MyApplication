package com.example.myapplication.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.local.UserProfile
import com.example.myapplication.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(private val repository: UserPreferencesRepository) : ViewModel() {
    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
        viewModelScope.launch {
            _userProfile.value = repository.userProfileFlow.first()
        }
    }

    fun updateName(name: String) { _userProfile.update { it.copy(name = name) } }
    fun updateAge(age: String) { _userProfile.update { it.copy(age = age) } }
    fun updateHeight(height: String) { _userProfile.update { it.copy(height = height) } }
    fun updateWeight(weight: String) { _userProfile.update { it.copy(weight = weight) } }
    fun updateGender(gender: String) { _userProfile.update { it.copy(gender = gender) } }
    fun updateActivityLevel(level: String) { _userProfile.update { it.copy(activityLevel = level) } }
    fun updateGoal(goal: String) { _userProfile.update { it.copy(goal = goal) } }
    fun updateDarkMode(enabled: Boolean) { _userProfile.update { it.copy(isDarkMode = enabled) } }

    fun validateAndSave(onComplete: () -> Unit) {
        val p = _userProfile.value
        when {
            p.name.isBlank() -> _error.value = "请输入您的昵称"
            p.age.toIntOrNull() == null || p.age.toInt() !in 1..120 -> _error.value = "请输入有效的年龄"
            p.height.toIntOrNull() == null || p.height.toInt() !in 50..250 -> _error.value = "请输入有效的身高"
            p.weight.toIntOrNull() == null || p.weight.toInt() !in 20..300 -> _error.value = "请输入有效的体重"
            else -> {
                saveProfile(onComplete)
            }
        }
    }

    fun saveProfile(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.saveUserProfile(_userProfile.value)
            onComplete()
        }
    }

    fun clearError() { _error.value = null }
}
