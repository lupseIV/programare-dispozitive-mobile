package com.example.myapp.books.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapp.MyApplication
import com.example.myapp.books.data.Book
import com.example.myapp.books.data.BookRepository
import com.example.myapp.core.ApiException
import com.example.myapp.core.data.remote.Api
import com.example.myapp.core.userMessage
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar

/** What the user is typing; numbers stay strings until they are validated. */
data class BookForm(
    val title: String = "",
    val author: String = "",
    val genre: String = "",
    val year: String = "",
    val pages: String = "",
    val read: Boolean = false,
    val rating: Int = 0,
    val notes: String = "",
) {
    companion object {
        fun of(book: Book) = BookForm(
            title = book.title,
            author = book.author,
            genre = book.genre,
            year = book.year.takeIf { it > 0 }?.toString() ?: "",
            pages = book.pages.takeIf { it > 0 }?.toString() ?: "",
            read = book.read,
            rating = book.rating,
            notes = book.notes,
        )
    }
}

data class BookUiState(
    val isNew: Boolean,
    val isLoading: Boolean = !isNew,
    val loadError: String? = null,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,      // last save/delete error
    val notice: String? = null,     // e.g. "changed on the server, reloaded"
    val isDone: Boolean = false,    // saved or deleted: close the screen
)

class BookViewModel(
    private val bookId: Long?,
    private val bookRepository: BookRepository,
) : ViewModel() {
    var form by mutableStateOf(BookForm())
        private set
    var uiState by mutableStateOf(BookUiState(isNew = bookId == null))
        private set

    /** The book as last known from the server; edits are applied on top of it (keeps id, version, photo, location). */
    private var original: Book = Book()

    init {
        if (bookId != null) load(bookId)
    }

    private fun load(id: Long) {
        viewModelScope.launch {
            // show the cached copy right away...
            val cached = withTimeoutOrNull(1_000) { bookRepository.bookStream(id).filterNotNull().first() }
            if (cached != null) {
                original = cached
                form = BookForm.of(cached)
                uiState = uiState.copy(isLoading = false)
            }
            // ...then make sure we edit the latest version
            runCatching { bookRepository.fetch(id) }
                .onSuccess { fresh ->
                    // if the user already started typing, keep the cached base: saving a stale
                    // version then gets a 409 and the conflict notice instead of a silent overwrite
                    if (cached == null || form == BookForm.of(cached)) {
                        original = fresh
                        form = BookForm.of(fresh)
                    }
                    uiState = uiState.copy(isLoading = false)
                }
                .onFailure { e ->
                    if (cached == null) uiState = uiState.copy(isLoading = false, loadError = e.userMessage())
                }
        }
    }

    fun onFormChange(newForm: BookForm) {
        form = newForm
        if (uiState.fieldErrors.isNotEmpty() || uiState.error != null) {
            uiState = uiState.copy(fieldErrors = emptyMap(), error = null)
        }
    }

    fun save() {
        val errors = validate(form)
        if (errors.isNotEmpty()) {
            uiState = uiState.copy(fieldErrors = errors)
            return
        }
        val book = original.copy(
            title = form.title.trim(),
            author = form.author.trim(),
            genre = form.genre.trim(),
            year = form.year.toIntOrNull() ?: 0,
            pages = form.pages.toIntOrNull() ?: 0,
            read = form.read,
            rating = form.rating,
            notes = form.notes.trim(),
        )
        viewModelScope.launch {
            uiState = uiState.copy(isSaving = true, error = null, notice = null, fieldErrors = emptyMap())
            try {
                if (uiState.isNew) bookRepository.create(book) else bookRepository.update(book)
                uiState = uiState.copy(isSaving = false, isDone = true)
            } catch (e: ApiException) {
                when (e.error.status) {
                    409 -> {
                        // someone changed it meanwhile: take their version, keep the user's edits on screen
                        val current = e.error.body?.getAsJsonObject("current")
                            ?.let { Api.gson.fromJson(it, Book::class.java) }
                        if (current != null) original = current
                        uiState = uiState.copy(
                            isSaving = false,
                            notice = "This book was changed on another device. Your edits are still here: save again to overwrite."
                        )
                    }

                    else -> uiState = uiState.copy(
                        isSaving = false,
                        fieldErrors = e.error.fields,
                        error = if (e.error.fields.isEmpty()) e.error.message else null
                    )
                }
            } catch (e: Exception) {
                uiState = uiState.copy(isSaving = false, error = e.userMessage())
            }
        }
    }

    fun delete() {
        val id = bookId ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isDeleting = true, error = null)
            try {
                bookRepository.delete(id)
                uiState = uiState.copy(isDeleting = false, isDone = true)
            } catch (e: Exception) {
                uiState = uiState.copy(isDeleting = false, error = e.userMessage())
            }
        }
    }

    fun dismissNotice() {
        uiState = uiState.copy(notice = null)
    }

    companion object {
        /** Same rules as the server (backend/handlers.go decodeAndValidate). */
        fun validate(form: BookForm): Map<String, String> {
            val errors = mutableMapOf<String, String>()
            if (form.title.isBlank()) errors["title"] = "Title is required"
            if (form.author.isBlank()) errors["author"] = "Author is required"
            if (form.year.isNotBlank()) {
                val year = form.year.toIntOrNull()
                if (year == null || year < 0 || year > Calendar.getInstance().get(Calendar.YEAR) + 1) errors["year"] = "Enter a valid year"
            }
            if (form.pages.isNotBlank()) {
                val pages = form.pages.toIntOrNull()
                if (pages == null || pages < 0) errors["pages"] = "Enter a number of pages"
            }
            return errors
        }

        fun Factory(bookId: Long?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app =
                    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MyApplication)
                BookViewModel(bookId, app.container.bookRepository)
            }
        }
    }
}
