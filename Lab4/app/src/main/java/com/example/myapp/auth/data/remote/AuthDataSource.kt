package com.example.myapp.auth.data.remote

import android.util.Log
import com.example.myapp.core.TAG
import com.example.myapp.core.data.remote.Api
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

class AuthDataSource {
    interface AuthService {
        @Headers("Content-Type: application/json")
        @POST("/api/auth/login")
        suspend fun login(@Body user: User): TokenHolder

        @POST("/api/auth/logout")
        suspend fun logout(): Response<Unit>
    }

    private val authService: AuthService = Api.retrofit.create(AuthService::class.java)

    suspend fun login(user: User): Result<TokenHolder> =
        try {
            Result.success(authService.login(user))
        } catch (e: Exception) {
            Log.w(TAG, "login failed", e)
            Result.failure(e)
        }

    suspend fun logout() {
        try {
            authService.logout()
        } catch (e: Exception) {
            Log.w(TAG, "logout request failed (ignored, the token is dropped anyway)", e)
        }
    }
}
