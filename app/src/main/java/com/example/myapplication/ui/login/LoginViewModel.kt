package com.example.myapplication.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.UserRepository
import com.example.myapplication.data.local.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class LoginUiState {
    object Idle : LoginUiState()
    object Loading : LoginUiState()
    data class Success(val username: String) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

class LoginViewModel(
    private val userRepository: UserRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState

    fun login(username: String, password: String, onLoginSuccess: () -> Unit) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = LoginUiState.Error("用户名或密码不能为空")
            return
        }

        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            val user = userRepository.login(username, password)
            if (user != null) {
                // 商用规范：登录成功后设置 Session，记录 UserId
                userPreferencesRepository.setLoginSession(username, true)
                _uiState.value = LoginUiState.Success(username)
                onLoginSuccess()
            } else {
                _uiState.value = LoginUiState.Error("用户名或密码错误")
            }
        }
    }

    fun register(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _uiState.value = LoginUiState.Error("用户名或密码不能为空")
            return
        }

        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            val success = userRepository.register(username, password)
            if (success) {
                _uiState.value = LoginUiState.Error("注册成功，请登录")
            } else {
                _uiState.value = LoginUiState.Error("注册失败，用户名可能已存在")
            }
        }
    }
}
