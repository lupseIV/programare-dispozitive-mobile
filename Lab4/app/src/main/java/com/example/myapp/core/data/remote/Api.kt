package com.example.myapp.core.data.remote

import com.example.myapp.BuildConfig
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object Api {
    // host:port of the books server; set apiHost in gradle.properties
    // (10.0.2.2 is the host machine as seen from the Android emulator)
    val host: String = BuildConfig.API_HOST
    private val httpUrl = "http://$host/"
    val wsUrl = "ws://$host/ws"

    val gson: Gson = GsonBuilder().create()

    /** Adds `Authorization: Bearer <jwt>` to every request once the user is logged in. */
    val tokenInterceptor = TokenInterceptor()

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(tokenInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(httpUrl)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
}
