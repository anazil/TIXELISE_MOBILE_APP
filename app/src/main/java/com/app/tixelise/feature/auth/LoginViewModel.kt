package com.app.tixelise.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.tixelise.core.network.ApiResult
import com.app.tixelise.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface LoginUiState {
    data object Idle : LoginUiState
    data object Loading : LoginUiState
    data object Success : LoginUiState
    data class Error(val message: String) : LoginUiState
}

class LoginViewModel : ViewModel() {

    private val authRepository = ServiceLocator.authRepository

    private val _state = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun login(tenantCode: String, username: String, password: String) {
        if (_state.value is LoginUiState.Loading) return

        if (tenantCode.isBlank() || username.isBlank() || password.isBlank()) {
            _state.value = LoginUiState.Error("Enter tenant code, username and password.")
            return
        }

        viewModelScope.launch {
            _state.value = LoginUiState.Loading
            _state.value = when (val result = authRepository.login(tenantCode, username, password)) {
                is ApiResult.Success -> LoginUiState.Success
                is ApiResult.Failure -> LoginUiState.Error(result.error.userMessage())
            }
        }
    }
}
