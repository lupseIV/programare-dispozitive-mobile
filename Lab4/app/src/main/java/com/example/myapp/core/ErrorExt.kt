package com.example.myapp.core

import com.example.myapp.core.data.remote.Api
import com.google.gson.JsonObject
import retrofit2.HttpException
import java.io.IOException

/** Error body the books server sends: {"error": "...", "fields": {"title": "title is required"}} */
data class ApiError(
    val status: Int,
    val message: String,
    val fields: Map<String, String> = emptyMap(),
    val body: JsonObject? = null,
)

/** Reads the JSON error body of an HTTP error. The body can be read only once, so call this once. */
fun HttpException.apiError(): ApiError {
    val raw = runCatching { response()?.errorBody()?.string() }.getOrNull()
    val json = runCatching { Api.gson.fromJson(raw, JsonObject::class.java) }.getOrNull()
    val message = json?.get("error")?.takeIf { it.isJsonPrimitive }?.asString ?: message()
    val fields = json?.getAsJsonObject("fields")?.entrySet()
        ?.associate { it.key to it.value.asString }
        .orEmpty()
    return ApiError(code(), message, fields, json)
}

/** Short message suitable for showing to the user. */
fun Throwable.userMessage(): String = when (this) {
    is ApiException -> error.message
    is HttpException -> apiError().message
    is IOException -> "Cannot reach the server at ${Api.host}"
    else -> message ?: javaClass.simpleName
}

/** An HttpException whose body has already been parsed. */
class ApiException(val error: ApiError) : Exception(error.message)
