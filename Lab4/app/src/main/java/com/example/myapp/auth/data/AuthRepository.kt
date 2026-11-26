package com.example.myapp.auth.data

import android.util.Base64
import android.util.Log
import com.example.myapp.auth.data.remote.AuthDataSource
import com.example.myapp.auth.data.remote.TokenHolder
import com.example.myapp.auth.data.remote.User
import com.example.myapp.core.TAG
import com.example.myapp.core.data.remote.Api
import org.json.JSONObject

class AuthRepository(private val authDataSource: AuthDataSource) {
    init {
        Log.d(TAG, "init")
    }

    suspend fun login(username: String, password: String): Result<TokenHolder> {
        val result = authDataSource.login(User(username, password))
        result.getOrNull()?.let { Api.tokenInterceptor.token = it.token }
        return result
    }

    /** Tells the server (best effort) and forgets the token. */
    suspend fun logout() {
        if (Api.tokenInterceptor.token != null) {
            authDataSource.logout()
        }
        Api.tokenInterceptor.token = null
    }

    companion object {
        /**
         * Reads the `exp` claim of a JWT (header.payload.signature, base64url encoded).
         * The signature is checked by the server; the app only uses this to skip a token
         * that has certainly expired instead of sending it.
         */
        fun isExpired(jwt: String, nowSeconds: Long = System.currentTimeMillis() / 1000): Boolean =
            try {
                val payload = jwt.split(".")[1]
                val json = String(
                    Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
                )
                val exp = JSONObject(json).optLong("exp", Long.MAX_VALUE)
                nowSeconds >= exp
            } catch (e: Exception) {
                Log.w("AuthRepository", "not a JWT", e)
                true
            }
    }
}
