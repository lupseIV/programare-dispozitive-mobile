package com.example.myapp.core.data.remote

import android.util.Log
import com.example.myapp.core.TAG
import okhttp3.Interceptor
import okhttp3.Response

class TokenInterceptor : Interceptor {
    @Volatile
    var token: String? = null

    /** Called when the server rejects our token (expired or invalid JWT). */
    @Volatile
    var onUnauthorized: (() -> Unit)? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = token
        if (token.isNullOrEmpty()) {
            return chain.proceed(original)
        }
        val request = original.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        val response = chain.proceed(request)
        if (response.code == 401) {
            Log.w(TAG, "401 for ${original.url}, token rejected")
            onUnauthorized?.invoke()
        }
        return response
    }
}
