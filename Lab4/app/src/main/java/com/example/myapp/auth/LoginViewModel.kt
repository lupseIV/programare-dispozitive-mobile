package com.example.myapp.auth

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapp.MyApplication
import com.example.myapp.auth.data.AuthRepository
import com.example.myapp.core.TAG
import com.example.myapp.core.data.UserPreferences
import com.example.myapp.core.data.UserPreferencesRepository
import com.example.myapp.core.userMessage
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class LoginUiState(
    val isAuthenticating: Boolean = false,
    val authenticationError: String? = null,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {
    var uiState: LoginUiState by mutableStateOf(LoginUiState())
        private set

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isEmpty()) {
            uiState = uiState.copy(authenticationError = "Enter your username and password")
            return
        }
        viewModelScope.launch {
            Log.v(TAG, "login...")
            uiState = uiState.copy(isAuthenticating = true, authenticationError = null)
            val result = authRepository.login(username.trim(), password)
            result.onSuccess {
                // saving the token makes the nav host move on to the book list
                userPreferencesRepository.save(
                    UserPreferences(it.user?.username ?: username.trim(), it.token)
                )
                uiState = uiState.copy(isAuthenticating = false)
            }.onFailure { e ->
                val message = if (e is HttpException && e.code() == 401)
                    "Invalid username or password" else e.userMessage()
                uiState = uiState.copy(isAuthenticating = false, authenticationError = message)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app =
                    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication)
                LoginViewModel(
                    app.container.authRepository,
                    app.container.userPreferencesRepository
                )
            }
        }
    }
}
