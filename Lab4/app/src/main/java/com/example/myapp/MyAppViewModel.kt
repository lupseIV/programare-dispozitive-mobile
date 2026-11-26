package com.example.myapp

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapp.auth.data.AuthRepository
import com.example.myapp.books.data.BookRepository
import com.example.myapp.core.TAG
import com.example.myapp.core.data.UserPreferences
import com.example.myapp.core.data.UserPreferencesRepository
import com.example.myapp.core.data.remote.Api
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class Session(val username: String, val token: String) {
    val isLoggedIn get() = token.isNotEmpty()
}

class MyAppViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository,
    private val bookRepository: BookRepository,
) : ViewModel() {

    /**
     * The saved login (null until DataStore has been read). The JWT is handed to the HTTP client
     * and the websocket *before* the UI sees it, so the list's first request already carries it.
     */
    val session: StateFlow<Session?> = userPreferencesRepository.userPreferencesStream
        .map { prefs ->
            val token = prefs.token.takeUnless { it.isEmpty() || AuthRepository.isExpired(it) } ?: ""
            Session(prefs.username, token)
        }
        .distinctUntilChanged()
        .onEach { session ->
            Log.d(TAG, "session loggedIn=${session.isLoggedIn}")
            val token = session.token.ifEmpty { null }
            Api.tokenInterceptor.token = token
            bookRepository.setToken(token)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun logout() {
        viewModelScope.launch {
            withTimeoutOrNull(2_000) { authRepository.logout() }
            Api.tokenInterceptor.token = null
            userPreferencesRepository.save(UserPreferences())
            bookRepository.clearLocal()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app =
                    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication)
                MyAppViewModel(
                    app.container.userPreferencesRepository,
                    app.container.authRepository,
                    app.container.bookRepository,
                )
            }
        }
    }
}
