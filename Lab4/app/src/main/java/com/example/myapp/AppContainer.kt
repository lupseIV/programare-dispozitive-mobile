package com.example.myapp.core

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.preferencesDataStore
import com.example.myapp.MyAppDatabase
import com.example.myapp.auth.data.AuthRepository
import com.example.myapp.auth.data.remote.AuthDataSource
import com.example.myapp.books.data.BookRepository
import com.example.myapp.books.data.remote.BookService
import com.example.myapp.books.data.remote.BookWsClient
import com.example.myapp.core.data.UserPreferences
import com.example.myapp.core.data.UserPreferencesRepository
import com.example.myapp.core.data.remote.Api
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

val Context.userPreferencesDataStore by preferencesDataStore(
    name = "user_preferences"
)

class AppContainer(val context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val bookService: BookService = Api.retrofit.create(BookService::class.java)
    private val bookWsClient: BookWsClient = BookWsClient(Api.okHttpClient)
    private val authDataSource: AuthDataSource = AuthDataSource()

    private val database: MyAppDatabase by lazy { MyAppDatabase.getDatabase(context) }

    val bookRepository: BookRepository by lazy {
        BookRepository(bookService, bookWsClient, database.bookDao())
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(authDataSource)
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(context.userPreferencesDataStore)
    }

    init {
        Log.d(TAG, "init")
        // the server rejected our JWT (expired, or signed with another secret): log out
        Api.tokenInterceptor.onUnauthorized = {
            Api.tokenInterceptor.token = null
            appScope.launch {
                userPreferencesRepository.save(UserPreferences())
                bookRepository.clearLocal()
            }
        }
    }
}
