package com.example.myapp.books.data

import android.util.Log
import com.example.myapp.books.data.local.BookDao
import com.example.myapp.books.data.remote.BookEvent
import com.example.myapp.books.data.remote.BookService
import com.example.myapp.books.data.remote.BookWsClient
import com.example.myapp.core.ApiException
import com.example.myapp.core.apiError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import retrofit2.HttpException

/**
 * Single source of truth for books: the UI observes the Room cache, which is filled from the
 * REST API (refresh / after each write) and kept up to date by the server's websocket events.
 */
class BookRepository(
    private val bookService: BookService,
    private val bookWsClient: BookWsClient,
    private val bookDao: BookDao,
) {
    private val tag = "BookRepository"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val bookStream: Flow<List<Book>> = bookDao.getAll()

    fun bookStream(id: Long): Flow<Book?> = bookDao.getById(id)

    /** Downloads all the user's books (page by page) and replaces the local cache. */
    suspend fun refresh() {
        Log.d(tag, "refresh")
        val all = mutableListOf<Book>()
        var page = 1
        do {
            val result = rethrowApiErrors { bookService.find(page = page) }
            all += result.items
            page++
        } while (result.items.isNotEmpty() && all.size < result.total)
        bookDao.replaceAll(all)
        Log.d(tag, "refresh succeeded, ${all.size} books")
    }

    /** Latest copy from the server (also stored locally). */
    suspend fun fetch(id: Long): Book {
        val book = rethrowApiErrors { bookService.read(id) }
        bookDao.insert(book)
        return book
    }

    suspend fun create(book: Book): Book {
        val created = rethrowApiErrors { bookService.create(book) }
        bookDao.insert(created)
        return created
    }

    /** @throws ApiException with status 409 and the server's copy in `body.current` on a version conflict */
    suspend fun update(book: Book): Book {
        val updated = rethrowApiErrors { bookService.update(book.id, book) }
        bookDao.insert(updated)
        return updated
    }

    suspend fun delete(id: Long) {
        val response = bookService.delete(id)
        if (!response.isSuccessful && response.code() != 404) {
            throw ApiException(HttpException(response).apiError())
        }
        bookDao.deleteById(id)
    }

    suspend fun clearLocal() = bookDao.deleteAll()

    // ---------- live updates ----------

    private var token: String? = null
    private var resumed = false
    private var reconnectJob: Job? = null

    /** Called with the JWT after login / when the app starts with a saved token; null on logout. */
    fun setToken(token: String?) {
        this.token = token
        reconnect()
    }

    /** The socket is kept open only while the app is in the foreground. */
    fun setResumed(resumed: Boolean) {
        this.resumed = resumed
        reconnect()
    }

    private var socketId = 0 // callbacks of sockets we closed on purpose are ignored

    @Synchronized
    private fun reconnect() {
        reconnectJob?.cancel()
        val id = ++socketId
        bookWsClient.close()
        val token = token
        if (token == null || !resumed) return
        bookWsClient.open(token, onEvent = ::handleEvent, onClosed = {
            // dropped by the server or the network: try again later
            synchronized(this) {
                if (id == socketId) {
                    reconnectJob = scope.launch {
                        delay(5_000)
                        synchronized(this@BookRepository) { if (id == socketId) reconnect() }
                    }
                }
            }
        })
    }

    private fun handleEvent(event: BookEvent) {
        scope.launch {
            when (event.type) {
                "created", "updated" -> bookDao.insert(event.payload)
                "deleted" -> bookDao.deleteById(event.payload.id)
            }
        }
    }

    private inline fun <T> rethrowApiErrors(block: () -> T): T =
        try {
            block()
        } catch (e: HttpException) {
            throw ApiException(e.apiError())
        }
}
