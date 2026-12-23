package com.example.repairjournalcomponose.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.repairjournalcomponose.data.AuthRepository
import com.example.repairjournalcomponose.data.AuthSessionStore
import com.example.repairjournalcomponose.data.UserAccount
import com.example.repairjournalcomponose.data.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionStore: AuthSessionStore
) : ViewModel() {

    private val _currentUser = MutableStateFlow<UserAccount?>(null)
    val currentUser: StateFlow<UserAccount?> = _currentUser.asStateFlow()

    private val _isCheckingSession = MutableStateFlow(true)
    val isCheckingSession: StateFlow<Boolean> = _isCheckingSession.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.ensureDemoAccounts()
            val savedId = sessionStore.getSavedUserId()
            if (savedId != null) {
                _currentUser.value = authRepository.getUserById(savedId)
            }
            _isCheckingSession.value = false
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun login(email: String, password: String, rememberMe: Boolean) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val result = authRepository.login(email, password)
            result.onSuccess { user ->
                sessionStore.saveSession(user.id, rememberMe)
                _currentUser.value = user
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Ошибка входа"
            }
            _isBusy.value = false
        }
    }

    fun quickDemoLogin(role: UserRole, rememberMe: Boolean = true) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val user = authRepository.getDemoAccount(role)
            if (user != null) {
                sessionStore.saveSession(user.id, rememberMe)
                _currentUser.value = user
            } else {
                _errorMessage.value = "Не удалось загрузить демо-аккаунт"
            }
            _isBusy.value = false
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        role: UserRole,
        department: String,
        rememberMe: Boolean = true
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val result = authRepository.register(name, email, password, role, department)
            result.onSuccess { user ->
                sessionStore.saveSession(user.id, rememberMe)
                _currentUser.value = user
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Ошибка регистрации"
            }
            _isBusy.value = false
        }
    }

    fun logout() {
        sessionStore.clearSession()
        _currentUser.value = null
        _errorMessage.value = null
    }

    companion object {
        fun provideFactory(
            authRepository: AuthRepository,
            sessionStore: AuthSessionStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                    return AuthViewModel(authRepository, sessionStore) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
