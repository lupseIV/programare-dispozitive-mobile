package com.example.myapp.auth.data.remote

/** Response of POST /api/auth/login: {"token": "<jwt>", "user": {"id": 1, "username": "alice"}} */
data class TokenHolder(
    val token: String,
    val user: AuthUser? = null,
)

data class AuthUser(
    val id: Long,
    val username: String,
)
