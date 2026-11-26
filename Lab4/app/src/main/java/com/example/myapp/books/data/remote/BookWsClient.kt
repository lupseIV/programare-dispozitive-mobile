package com.example.myapp.books.data.remote

import android.util.Log
import com.example.myapp.books.data.Book
import com.example.myapp.core.data.remote.Api
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** {"type": "created" | "updated" | "deleted", "payload": {...book...}} */
data class BookEvent(val type: String, val payload: Book)

/**
 * Live notifications from the server. The socket authenticates with the JWT in the query string
 * (`/ws?token=`), since the server only sends a user the events about their own books.
 */
class BookWsClient(private val okHttpClient: OkHttpClient) {
    private val tag = "BookWsClient"
    private var webSocket: WebSocket? = null

    fun open(token: String, onEvent: (BookEvent) -> Unit, onClosed: () -> Unit) {
        close()
        // the ws:// scheme is not accepted by HttpUrl, so build it as http:// and let OkHttp map it
        val url = Api.wsUrl.replaceFirst("ws://", "http://").toHttpUrl().newBuilder()
            .addQueryParameter("token", token)
            .build()
        Log.d(tag, "open ${url.encodedPath}")
        webSocket = okHttpClient.newWebSocket(
            Request.Builder().url(url).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    Log.d(tag, "onOpen")
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    Log.d(tag, "onMessage $text")
                    runCatching { Api.gson.fromJson(text, BookEvent::class.java) }
                        .onSuccess { if (it?.payload != null) onEvent(it) }
                        .onFailure { Log.w(tag, "bad event", it) }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    Log.d(tag, "onClosed $code $reason")
                    onClosed()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.w(tag, "onFailure ${response?.code}", t)
                    onClosed()
                }
            })
    }

    fun close() {
        webSocket?.close(1000, null)
        webSocket = null
    }
}
